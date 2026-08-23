# Arquitetura — Volsung HRMS

O Volsung é o HRMS da Asgard Cloud. A aplicação é composta por um frontend Angular, uma API Java com Spring Boot e um banco PostgreSQL. A infraestrutura roda em uma VPS Ubuntu e é publicada atrás da Cloudflare.

## Visão da aplicação

- **Frontend:** Angular, responsável pela interface utilizada por colaboradores, gestores e equipe de RH.
- **Backend:** Java com Spring Boot, onde ficam as regras de negócio, a API e o controle de acesso às informações.
- **Banco de dados:** PostgreSQL, responsável pela persistência dos dados do HRMS.
- **Identidade:** Keycloak para autenticação e autorização, integrado ao OpenLDAP para consulta de usuários e grupos.
- **Proxy reverso:** Nginx, responsável por receber as requisições web, servir o frontend e encaminhar chamadas da API para o backend.
- **Containers:** Docker e Docker Compose são usados para organizar e executar os serviços da aplicação.

## Fluxo de acesso

O usuário acessa o Volsung pelo navegador. A requisição passa primeiro pela Cloudflare, onde o domínio é gerenciado e protegido pelo WAF. Em seguida, ela chega à VPS.

Na VPS, o firewall do provedor e o firewall do Ubuntu filtram o tráfego antes de ele chegar ao Nginx. O Nginx entrega os arquivos do Angular e encaminha as chamadas da API para o Spring Boot. O backend consulta o PostgreSQL apenas pela rede interna da aplicação.

O fluxo é, portanto:

1. Navegador do usuário.
2. Cloudflare — DNS, WAF e proteção da borda.
3. Firewall da VPS.
4. Firewall do Ubuntu.
5. Nginx.
6. Angular ou API Spring Boot.
7. PostgreSQL, quando a operação precisa de dados.

O PostgreSQL não fica exposto à internet. Da mesma forma, o backend não deve ser acessado diretamente pelo público: o Nginx é a entrada da aplicação.

## Autenticação

O login é centralizado no Keycloak. Quando alguém abre o Volsung, o Angular direciona o usuário ao Keycloak para autenticação. O Keycloak consulta o OpenLDAP para validar o usuário e seus grupos.

Depois do login, o Keycloak entrega os tokens de acesso para o frontend. Em cada chamada à API, o Angular envia o token e o Spring Boot valida se o usuário está autenticado e se possui o papel necessário para aquela operação.

Essa separação evita que o Volsung armazene senhas de usuários e mantém regras de acesso concentradas no Keycloak.

## Segurança de borda e acessos internos

A Cloudflare fica na frente da aplicação pública, protegendo o domínio com WAF e filtrando tráfego antes que ele alcance a VPS. A origem continua protegida pelo firewall da VPS e pelas regras do Ubuntu.

Serviços que não precisam estar expostos publicamente são acessados pelo **Cloudflare Zero Trust**. O **Cloudflare Tunnel** cria uma conexão segura entre a VPS e a Cloudflare, sem abrir portas públicas para esses serviços. O **Cloudflare Access** controla quem pode acessá-los, com autenticação e políticas de acesso.

Esse fluxo é usado para recursos administrativos e internos, como acesso remoto à infraestrutura, painéis de administração ou serviços de suporte que não fazem parte da aplicação pública.

## Docker

Os componentes do Volsung são executados em containers Docker e organizados com Docker Compose. Isso mantém os serviços separados e torna a implantação reproduzível.

O Nginx fica na borda da stack. O frontend, backend, Keycloak, OpenLDAP e PostgreSQL se comunicam pela rede interna definida pelo Compose. Apenas os serviços que precisam receber tráfego externo são publicados; banco, LDAP e portas internas da API permanecem restritos.

## Entrega contínua com GitHub Actions

O processo de entrega possui duas camadas.

### 1. Runner online

O runner online do GitHub Actions executa o trabalho de integração:

1. Faz o checkout do código.
2. Executa os testes do frontend e do backend.
3. Gera as imagens Docker.
4. Publica as imagens no GitHub Container Registry (GHCR).

Essa camada constrói e valida o que será entregue, sem depender diretamente da VPS de produção.

### 2. Runner self-hosted

O runner self-hosted fica no ambiente da VPS e cuida apenas da atualização da aplicação. Ele não faz build das imagens: baixa as versões publicadas no GHCR e atualiza os serviços com Docker Compose.

O fluxo é simples:

1. O runner faz `docker pull` das imagens publicadas no GHCR.
2. O runner executa `docker compose up -d`.
3. O Docker recria apenas os containers necessários com a nova versão.

Com isso, o build acontece no GitHub Actions e a VPS recebe imagens já testadas e versionadas.

## Resumo das responsabilidades

| Componente | Responsabilidade |
| --- | --- |
| Cloudflare | DNS, WAF e proteção da borda pública |
| Cloudflare Zero Trust | Acesso seguro a serviços internos por Tunnel e Access |
| Firewall da VPS | Primeira camada de filtragem antes do servidor |
| Ubuntu firewall | Controle de portas e tráfego no sistema operacional |
| Nginx | Entrada HTTP(S), frontend Angular e proxy para a API |
| Angular | Interface web do Volsung |
| Spring Boot | API e regras de negócio do HRMS |
| Keycloak | Login, tokens e controle de acesso |
| OpenLDAP | Diretório de usuários e grupos |
| PostgreSQL | Dados transacionais do Volsung |
| Docker Compose | Execução e organização dos serviços |
| GitHub Actions | Testes, build e publicação de imagens |
| GHCR | Registro das imagens Docker da aplicação |

## Boas práticas operacionais

- O banco de dados e o OpenLDAP não devem ter portas públicas.
- O acesso administrativo deve acontecer pelo Cloudflare Zero Trust sempre que possível.
- Segredos, senhas, tokens e credenciais não devem ficar no repositório nem nas imagens Docker.
- Imagens publicadas no GHCR devem ser versionadas para permitir rollback.
- Backups do PostgreSQL devem ser executados e testados periodicamente.
- Logs não devem registrar senhas, tokens ou dados sensíveis de colaboradores.
