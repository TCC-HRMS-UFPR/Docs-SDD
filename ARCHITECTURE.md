# Arquitetura — Volsung HRMS

O Volsung é o HRMS da Asgard Cloud. A aplicação é composta por um frontend Angular, uma API Java com Spring Boot e um banco PostgreSQL. A infraestrutura roda em uma VPS Ubuntu e é publicada atrás da Cloudflare.

## Visão da aplicação

- **Frontend:** Angular, responsável pela interface utilizada por colaboradores, gestores e equipe de RH.
- **Backend:** Java com Spring Boot, onde ficam as regras de negócio, a API e o controle de acesso às informações.
- **Banco de dados:** PostgreSQL, responsável pela persistência dos dados do HRMS.
- **Documentos de admissão:** binários privados no Cloudflare R2, com upload,
  listagem e download autenticados pelo backend; a etapa é opcional para RH.
- **Identidade:** Keycloak para autenticação e autorização, integrado ao OpenLDAP para consulta de usuários e grupos.
- **Proxy reverso:** Nginx, responsável por receber as requisições web, servir o frontend e encaminhar chamadas da API para o backend.
- **Containers:** Docker e Docker Compose são usados para organizar e executar os serviços da aplicação.

## Fluxo de acesso

O usuário acessa o Volsung pelo navegador. A requisição passa primeiro pela Cloudflare, onde o domínio é gerenciado e protegido pelo WAF. O Cloudflare Tunnel é a única entrada remota para a VPS; ele encaminha somente para listeners loopback do Nginx.

Na VPS, o firewall do provedor e o firewall do Ubuntu filtram o tráfego antes de ele chegar ao Nginx. O Nginx entrega os arquivos do Angular e encaminha as chamadas da API para o Spring Boot. O backend consulta o PostgreSQL apenas pela rede interna da aplicação.

O fluxo é, portanto:

1. Navegador do usuário.
2. Cloudflare — DNS, WAF, Tunnel e proteção da borda.
3. Firewall da VPS.
4. Firewall do Ubuntu.
5. Nginx em `127.0.0.1`.
6. Angular, Keycloak ou API Spring Boot na rede Docker interna.
7. PostgreSQL, quando a operação precisa de dados.

O PostgreSQL não fica exposto à internet. Da mesma forma, o backend não deve ser acessado diretamente pelo público: o Nginx é a entrada da aplicação.

## Autenticação

O login é centralizado no Keycloak. O Angular usa Authorization Code com PKCE
S256 e encaminha o navegador para o caminho `/auth` do mesmo hostname HTTPS
público; o Nginx faz o proxy interno para o Keycloak. O Keycloak consulta o
OpenLDAP com uma conta de busca restrita e autentica o usuário no diretório.

Depois do login, o Keycloak entrega tokens de acesso ao frontend sem client
secret. Em chamadas relativas a `/api`, o Angular envia o Bearer. O Spring
Boot valida assinatura, issuer público, audience `spring-backend` e lê somente
`resource_access.spring-backend.roles` para autorização. Guards do Angular
melhoram a navegação, mas não substituem a decisão do servidor.

Essa separação evita que o Volsung armazene senhas de usuários e mantém a
identidade concentrada no Keycloak. O realm é aplicado de forma declarativa e
idempotente por `keycloak-config-cli`; o banco do Keycloak é separado do banco
transacional do HRMS.

As páginas de login do realm usam o tema `volsung`, compilado com
Keycloakify/Angular e incorporado como JAR no build da imagem
`volsung-keycloak`. Login, recuperação/troca de senha, ações obrigatórias e
TOTP preservam os formulários e fluxos do Keycloak. O Admin Console não recebe
esse tema e continua acessível somente pela origem administrativa sob Cloudflare
Access.

O usuário administra senha, TOTP e passkeys/WebAuthn pela área de segurança do
Volsung, que o redireciona ao **Keycloak Account Console v3**. Esse console
continua sendo a interface oficial do Keycloak: o tema-filho estático
`keycloak.v3` apenas aplica logo, cores, tipografia e foco Volsung, sem recriar
a gestão de credenciais em Angular. Assim, métodos novos suportados pelo
Keycloak, incluindo passkeys, permanecem disponíveis sem uma implementação
paralela.

O Browser Flow `volsung-browser` usa senha como caminho padrão, pede TOTP após
a senha somente para quem já o configurou e disponibiliza WebAuthn passwordless
como alternativa voluntária. TOTP e passkeys não são impostos por padrão.

## Primeiro acesso por e-mail

Na efetivação da admissão, o backend cria a identidade no Keycloak e usa Resend
para enviar as instruções de acesso. A senha temporária é marcada para troca no
primeiro login e nunca integra a resposta da API, a interface ou logs. Se o e-mail
falhar, a transação não efetiva a admissão e a identidade recém-criada é removida
por compensação.

## Segurança de borda e acessos internos

A Cloudflare fica na frente da aplicação pública, protegendo o domínio com WAF e filtrando tráfego antes que ele alcance a VPS. A origem continua protegida pelo firewall da VPS e pelas regras do Ubuntu.

Serviços que não precisam estar expostos publicamente são acessados pelo **Cloudflare Zero Trust**. O **Cloudflare Tunnel** cria uma conexão segura entre a VPS e a Cloudflare, sem abrir portas públicas para esses serviços. O **Cloudflare Access** controla quem pode acessá-los, com autenticação e políticas de acesso.

Esse fluxo é usado para recursos administrativos e internos. Em especial,
`keycloakadmin` chega somente a `127.0.0.1:8081` e `ldapadmin` somente a
`127.0.0.1:8082`; ambos exigem política explícita de Cloudflare Access. O
phpLDAPadmin permanece em Compose externo, sem porta, e o Nginx o alcança por
rede Docker interna. O listener público da aplicação nega `/auth/admin/`:
`KC_HOSTNAME_ADMIN` determina URLs do console, mas não substitui esse bloqueio
do proxy para a Admin REST API.

## Docker

Os componentes do Volsung são executados em containers Docker e organizados com Docker Compose. Isso mantém os serviços separados e torna a implantação reproduzível.

O Nginx fica na borda da stack. O frontend, backend, Keycloak, OpenLDAP e
PostgreSQL se comunicam pela rede interna definida pelo Compose. Apenas o
Nginx possui listeners no host, em loopback (`8080`, `8081`, `8082`); banco,
LDAP, Keycloak e API não possuem `ports:`.

## Documentos de admissão e Cloudflare R2

O backend contém uma porta de armazenamento com adaptador S3 compatível para o
**Cloudflare R2**, desativado por padrão. Ao receber
`VOLSUNG_DOCUMENTOS_R2_ENABLED=true`, endpoint HTTPS, bucket e credenciais de
acesso mantidos fora do Git, o fluxo aceita PDF/JPEG/PNG de até 10 MiB.

O bucket deve permanecer privado. A API Spring Boot é a autoridade para validar
assinatura binária/tamanho e decidir quem pode enviar ou recuperar um documento;
o frontend não recebe a chave de acesso, chave opaca nem URLs públicas/permanentes
de objetos. O PostgreSQL preserva metadados e checksum; reenvios criam uma nova
versão histórica e não removem a anterior.
O cliente usa path-style, região `auto` e desativa o encoding chunked, exigidos
pela compatibilidade do R2 com o AWS SDK Java v2. Sem a configuração segura do
R2, a API falha fechada para documentos (HTTP 503), sem impedir as demais etapas
da admissão.

## Gestão de colaboradores ativos e histórico

As rotas `/api/colaboradores` são exclusivas dos perfis de RH e atendem apenas
colaboradores em estado `ATIVO`. Dados pessoais são atualizados sem troca de CPF
ou data de nascimento; uma alteração efetiva grava um snapshot anterior/novo,
data/hora e ator em `historicos_cadastrais_colaborador`, além do evento de
auditoria. Quando o nome muda, o backend atualiza a representação correspondente
no Keycloak para manter a identidade exibida coerente com o cadastro de RH. A
alteração do e-mail pessoal é validada como única e sincronizada com a identidade
de acesso, com compensação se a transação local não confirmar.

Mudanças contratuais não sobrescrevem a vigência anterior: ela recebe data de
fim, suas rubricas são encerradas e uma nova `alteracoes_contratuais` registra
cargo, departamento, jornada, tipo, remuneração, término previsto, cláusula,
motivo e rubricas na nova data de vigência. A tela RH permite consultar ambas as
trilhas. CPF continua fora desse fluxo; o e-mail pessoal pertence à atualização
cadastral, que mantém identidade e diretório coerentes.

## Entrega contínua com GitHub Actions

O processo de entrega possui duas camadas.

### 1. Runner online

O runner online do GitHub Actions executa o trabalho de integração:

1. Faz o checkout do código.
2. Executa scanner de segredos, testes do frontend e do backend com
   credenciais efêmeras.
3. Reutiliza JAR e Angular da mesma execução, constrói as quatro imagens em
   paralelo e verifica as proteções do proxy. Compose, configuração declarativa
   do realm e JAR do tema são verificados sem iniciar a pilha de identidade.
4. Em push na `main`, publica as próprias imagens verificadas no GHCR, com tag
   imutável.

Essa camada constrói e valida o que será entregue, sem depender diretamente da VPS de produção.

### 2. Runner self-hosted

O runner self-hosted fica no ambiente da VPS e cuida apenas da atualização da aplicação. Ele não faz build das imagens: baixa as versões publicadas no GHCR e atualiza os serviços com Docker Compose.

O fluxo é simples:

1. O runner faz `docker pull` das imagens publicadas no GHCR.
2. O runner inicia somente as dependências necessárias, executa o
   `keycloak-config-cli` e falha se a configuração declarativa não convergir.
3. O runner atualiza backend e frontend sem `--remove-orphans` ou remoção de
   volumes.

Com isso, o build acontece no GitHub Actions e a VPS recebe imagens já testadas e versionadas.

## Resumo das responsabilidades

| Componente            | Responsabilidade                                                 |
| --------------------- | ---------------------------------------------------------------- |
| Cloudflare            | DNS, WAF e proteção da borda pública                             |
| Cloudflare Zero Trust | Acesso seguro a serviços internos por Tunnel e Access            |
| Firewall da VPS       | Primeira camada de filtragem antes do servidor                   |
| Ubuntu firewall       | Controle de portas e tráfego no sistema operacional              |
| Nginx                 | Entrada HTTP(S), frontend Angular e proxy para a API             |
| Angular               | Interface web do Volsung                                         |
| Spring Boot           | API e regras de negócio do HRMS                                  |
| Keycloak              | Login, tokens, controle de acesso e tema de autenticação Volsung |
| OpenLDAP              | Diretório de usuários e grupos                                   |
| PostgreSQL            | Dados transacionais do Volsung                                   |
| Cloudflare R2         | Armazenamento privado de binários de documentos de admissão      |
| Docker Compose        | Execução e organização dos serviços                              |
| GitHub Actions        | Testes, build e publicação de imagens                            |
| GHCR                  | Registro das imagens Docker da aplicação                         |

## Boas práticas operacionais

- O banco de dados, OpenLDAP, Keycloak e backend não devem ter portas públicas.
- O acesso administrativo deve acontecer pelo Cloudflare Zero Trust sempre que possível.
- `keycloakadmin` e `ldapadmin` devem ter Cloudflare Access configurado antes
  de qualquer uso externo.
- Segredos, senhas, tokens e credenciais não devem ficar no repositório nem nas imagens Docker.
- Imagens publicadas no GHCR devem ser versionadas para permitir rollback.
- Backups do PostgreSQL devem ser executados e testados periodicamente.
- Logs não devem registrar senhas, tokens ou dados sensíveis de colaboradores.
