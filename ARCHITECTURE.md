# Arquitetura — Volsung HRMS

Este documento descreve a aplicação e a implantação definidas pelo código, Compose e workflows do repositório. O [README](README.md) apresenta o estado funcional e os comandos de desenvolvimento. Configurações externas à stack, como Cloudflare e firewalls da VPS, são dependências operacionais; sua presença na documentação não comprova o estado do ambiente publicado.

## Componentes e responsabilidades

A aplicação é um backend modular Spring Boot, uma SPA Angular e serviços separados de identidade e persistência. A imagem do frontend incorpora o Nginx e os arquivos estáticos do Angular.

| Componente                     | Responsabilidade e referência                                                                                                                                             |
| ------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Angular                        | Interface, formulários, rotas por perfil e integração OIDC; configuração pública carregada de `/assets/runtime-config.json`. Fontes em `frontend/src/app`.                |
| Spring Boot                    | API, validação, autorização, regras de admissão/colaboradores, folha de pagamento (motor de cálculo) e auditoria. Módulos em `backend/src/main/java/br/ufpr/hrms/modulo`. |
| PostgreSQL `postgres`          | Dados transacionais do HRMS: organização, colaboradores, contratos, dependentes, documentos, históricos, folha e auditoria.                                               |
| Keycloak                       | Autenticação, emissão de tokens, perfis e gestão de credenciais no realm `volsung`.                                                                                       |
| PostgreSQL `postgres-keycloak` | Persistência exclusiva do Keycloak, em serviço e volume separados do HRMS.                                                                                                |
| OpenLDAP                       | Diretório de identidade e grupos de perfil, consultado e atualizado pelo Keycloak.                                                                                        |
| `keycloak-config-cli`          | Aplicação declarativa do realm após a disponibilidade de Keycloak e LDAP.                                                                                                 |
| Nginx                          | Angular, proxy `/api` e `/auth`, bloqueio administrativo na origem pública e listeners de administração.                                                                  |
| R2 / Resend / ViaCEP           | Documentos privados via backend; e-mail de primeiro acesso via backend e recuperação via SMTP do Keycloak; consulta de CEP pelo navegador.                                |

```mermaid
flowchart LR
    browser[Navegador] --> nginx[Nginx / Angular]
    nginx -->|/api| api[Spring Boot]
    nginx -->|/auth| kc[Keycloak]
    api --> db[(PostgreSQL HRMS)]
    api -->|Admin API| kc
    kc --> ldap[OpenLDAP]
    kc --> kcdb[(PostgreSQL Keycloak)]
    api --> r2[Cloudflare R2 privado]
    api -->|API HTTP| resend[Resend]
    api -->|Chat Completions + JSON Schema| aig[Cloudflare AI Gateway]
    aig --> rota[Rota dinâmica de assistência RH]
    rota --> modelo[Provedor selecionado externamente]
    kc -->|SMTP TLS| resend
```

## Hospedagem, domínios e exposição

O desenho de hospedagem usa uma VPS Ubuntu com Docker Compose e runner self-hosted. O Cloudflare Tunnel é a entrada remota prevista e encaminha tráfego para o Nginx em loopback.

Os hostnames abaixo constam de [.env.example](.env.example):

| Hostname                         | Destino na VPS          | Finalidade                                                                    |
| -------------------------------- | ----------------------- | ----------------------------------------------------------------------------- |
| `volsung.asgard-cloud.net`       | `http://127.0.0.1:8080` | Aplicação, `/api` e autenticação pública em `/auth`.                          |
| `keycloakadmin.asgard-cloud.net` | `http://127.0.0.1:8081` | Console e API administrativos do Keycloak sob `/auth`, com Cloudflare Access. |

DNS e HTTPS público são gerenciados na Cloudflare; WAF e Access precisam ser configurados na conta. O Tunnel estabelece a conexão de saída da VPS, sem exigir abertura pública desses listeners. Os firewalls do provedor e do Ubuntu restringem a exposição da origem e devem permitir a conectividade necessária ao Tunnel e aos serviços externos. Não há uma cadeia HTTP passando por portas públicas da VPS antes do Nginx.

O TLS público termina na Cloudflare. Nginx, backend e Keycloak usam HTTP internamente; Nginx informa `X-Forwarded-Proto: https` e porta `443`, e Keycloak usa `KC_PROXY_HEADERS=xforwarded`. O acesso LDAP declarado é `ldap://openldap:389`, restrito à rede Docker `identity`; não há LDAPS configurado no repositório.

### Redes e ferramentas administrativas

Os dois Compose publicam somente `127.0.0.1:8080`, `8081` e `8082`, todos no serviço `frontend`. API, PostgreSQL, Keycloak e OpenLDAP não têm `ports:` no host.

| Rede                          | Participantes                                                          | Uso                                               |
| ----------------------------- | ---------------------------------------------------------------------- | ------------------------------------------------- |
| `application`                 | Frontend/Nginx, backend e Keycloak                                     | Proxy da API e saída externa (API/SMTP).          |
| `data` (`internal: true`)     | Backend e PostgreSQL HRMS                                              | Persistência transacional.                        |
| `identity` (`internal: true`) | Backend, frontend/Nginx, Keycloak, CLI, OpenLDAP e PostgreSQL Keycloak | Login e administração interna de identidade.      |
| `ldap-tools` (externa)        | Frontend/Nginx e ferramenta provisionada separadamente                 | Acesso ao phpLDAPadmin por `LDAP_ADMIN_UPSTREAM`. |

O phpLDAPadmin não é um serviço deste Compose. Sua stack deve disponibilizar a rede externa e um upstream interno alcançável pelo Nginx, sem publicar uma porta administrativa na internet.

Os dois hostnames administrativos exigem políticas explícitas de Cloudflare Access. O listener público retorna `404` para `/auth/admin/`; `KC_HOSTNAME_ADMIN` define URLs, mas o bloqueio do proxy é que impede a exposição pública da Admin REST API. Não há outros painéis administrativos provisionados nesta stack.

### Proteções do proxy

A SPA recebe CSP, `X-Content-Type-Options`, `X-Frame-Options` e `Referrer-Policy`. A CSP permite a consulta a `https://viacep.com.br` e restringe framing à mesma origem. Os documentos de iframe de sessão/cookies do Keycloak têm uma exceção específica para a origem administrativa indicada por `KEYCLOAK_ADMIN_PUBLIC_ORIGIN`. Essa configuração é verificada pelo [script de inspeção do proxy](frontend/nginx/verify-keycloak-frame-ancestors.sh).

`/health` verifica somente o Nginx. `/api/status` é público e confirma a resposta da API; esses endpoints não comprovam login, envio de e-mail ou operações no R2.

## Identidade e autorização

### Login e perfis

1. Angular inicia OIDC com o cliente público `angular-frontend`, Authorization Code e PKCE S256; não recebe client secret.
2. O navegador acessa o Keycloak em `KEYCLOAK_PUBLIC_URL`, normalmente `/auth` na mesma origem da aplicação.
3. Keycloak autentica o usuário federado no OpenLDAP e emite um token com audiência `spring-backend`.
4. Angular envia Bearer apenas nas chamadas relativas a `/api`. Spring Security valida assinatura, emissor, expiração, `nbf` e audiência; lê os papéis de `resource_access.spring-backend.roles`.

A API é stateless, exige autenticação por padrão e aplica autorização por método. Guards e menus do Angular orientam a navegação. Os endpoints de manutenção de colaboradores e documentos são restritos a `FUNCIONARIO_RH` e `GESTOR_RH`; alterações de cargo, departamento ou remuneração de colaborador ativo exigem `GESTOR_RH`.

Os grupos LDAP são planos: `FUNCIONARIO`, `GESTOR`, `FUNCIONARIO_RH`, `GESTOR_RH` e `ADMIN`. O realm atribui aos grupos os papéis efetivos do cliente `spring-backend`: gestor e RH incluem funcionário; gestor de RH acumula funcionário, gestor e RH. A árvore de departamentos e a relação de gestão pertencem ao PostgreSQL, não ao LDAP. O perfil `ADMIN` de identidade não implica acesso às operações de RH.

### Administração de perfis

A rota Angular `/gestor-rh/permissoes` e a API `/api/colaboradores/{id}/perfis` permitem ao Gestor de RH visualizar grupos de acesso e atribuir/remover somente `GESTOR` e `FUNCIONARIO_RH`. O servidor exige `GESTOR_RH` no JWT e consulta a associação atual do ator no Keycloak. Alvos são colaboradores ativos com perfil base `FUNCIONARIO`; a própria conta e contas nos grupos `GESTOR_RH`/`ADMIN` permitem somente consulta. Mudanças usam grupos LDAP pela Admin API, auditoria existente e encerramento das sessões do alvo. Perfis privilegiados e administração técnica ficam com a equipe de identidade.

### Federação e provisionamento

O provedor LDAP usa `WRITABLE` e `syncRegistrations=true`. A conta de bind pode manter a identidade mínima, alterar senha e membros dos grupos pré-criados; as ACLs não permitem leitura de hashes nem alteração da estrutura do diretório. O e-mail pessoal único é usado para login; o `uid` técnico tem formato `colaborador-{id}`. Apagar um usuário pelo Keycloak remove a entrada do LDAP, mas não o `member` dos grupos; o overlay `refint` faz essa limpeza, e o entrypoint do OpenLDAP remove na subida as referências deixadas antes dele (A-25).

O backend não acessa LDAP diretamente. Ele usa Keycloak Admin API com o cliente confidencial `hrms-admission-service`, sua service account e o papel `realm-management.manage-users`. A admissão comum concede `FUNCIONARIO`; não há seleção de perfis privilegiados no formulário de admissão. Mudanças de nome/e-mail pessoal na manutenção cadastral são propagadas ao Keycloak, com tentativa de compensação se a transação local falhar.

O realm é reconciliado por `keycloak-config-cli` 6.5.1, a partir de [volsung-realm.json](identity/keycloak/config/volsung-realm.json). O CLI recebe segredos por ambiente e executa antes da aplicação. O JWT usa emissor público canônico e JWK Set interno, evitando depender do Tunnel para buscar as chaves.

### Senha, TOTP e WebAuthn

O tema de login é compilado com Keycloakify/Angular e incorporado à imagem do Keycloak. A Segurança da Conta nativa (`/trocar-senha`) consulta metadados da própria conta em `/api/conta/credenciais`. Cadastro TOTP/passkey e remoção usam AIA oficiais com reautenticação (`maxAge=0`), confirmação tematizada e retorno ao Volsung. Não há redirecionamento ao Account Console nem tokens administrativos no navegador. O Admin Console mantém o tema padrão.

O flow `volsung-browser` oferece senha como padrão, TOTP após a senha para usuários que já o configuraram e WebAuthn passwordless como alternativa voluntária. As ações de registro estão habilitadas, sem impor TOTP/passkey a todos. Os vínculos `account.manage-account` e `account.view-groups` de `account-console` são preservados na configuração declarativa. O aceite de registro/login por passkey requer navegador e dispositivo compatíveis em HTTPS.

Recuperação de senha usa o fluxo oficial do Keycloak, com link de uso único por dez minutos e formulário Keycloakify Volsung. O SMTP TLS do Resend reutiliza a chave/remetente da plataforma, fornecidos ao CLI por ambiente. O Keycloak participa da rede `application` para essa saída externa. A resposta não revela se a conta existe. Comprimento (12), complexidade e restrições de usuário/e-mail são validados pelo Keycloak; histórico das últimas cinco senhas é mantido no armazenamento local do Keycloak ou, para usuários federados, pelo overlay `ppolicy` do OpenLDAP.

## Integrações externas

### Documentos de admissão — Cloudflare R2

O backend usa uma interface de armazenamento com adaptador S3 do AWS SDK Java v2. Quando R2 está habilitado, valida endpoint HTTPS e parâmetros obrigatórios, usa região `auto`, path-style e `chunkedEncodingEnabled(false)`.

A API `/api/admissoes/{admissaoId}/documentos` permite listagem, upload multipart e download autenticado por RH. Upload exige admissão em andamento; após efetivação, os anexos continuam disponíveis para consulta/download. A etapa é opcional e não impede efetivação sem anexos.

O serviço valida a assinatura binária de PDF, JPEG ou PNG e limita o arquivo a 10 MiB; os limites HTTP do proxy e do multipart também se aplicam. O bucket deve permanecer privado. Binários ficam no R2; PostgreSQL guarda tipo, nome original, tamanho, checksum, chave de objeto, instante e ator. Cada reenvio cria outro objeto/registro e preserva os anteriores; o frontend não recebe credenciais, chave de objeto ou URL pública permanente.

Se a transação falhar após armazenar o objeto, o backend registra uma pendência de compensação em transação independente e tenta removê-lo. Um reconciliador agendado repete a limpeza quando R2 está habilitado. Com R2 desativado, upload/download retornam indisponibilidade (HTTP 503); metadados já persistidos podem ser listados.

Bucket, credenciais e política de acesso precisam ser provisionados fora do repositório. Não há política implementada de retenção/descarte nem verificação antimalware do conteúdo.

### Primeiro acesso — Resend

Na efetivação, o backend provisiona a identidade no Keycloak, configura senha temporária com troca obrigatória e envia as instruções ao e-mail pessoal pelo SDK Resend. A senha existe em memória para provisionamento/envio e não integra resposta HTTP, interface, logs ou persistência do HRMS.

Resend precisa estar explicitamente habilitado, com chave, remetente e URL HTTPS da aplicação. O domínio remetente deve ser verificado no Resend, usando na Cloudflare os registros DNS fornecidos pelo serviço; nomes e valores de registros não são fixados no projeto.

Se a configuração ou o envio falhar, a admissão não é efetivada e o rollback tenta remover a identidade criada. Não há confirmação de recebimento pelo destinatário nem uma transação distribuída entre PostgreSQL, Keycloak e Resend. Falhas de compensação de identidade são registradas, mas ainda não têm reconciliação durável.

## Folha de pagamento

O módulo `folha_pagamento` calcula a folha a partir de variáveis configuradas pelo Gestor de RH: entradas do mês, valores do contrato e cálculos com expressões SpEL restritas (lista de nós permitidos e `SimpleEvaluationContext`), organizados num grafo acíclico. Cada envio de eventos de jornada é gravado e calculado em segundo plano, depois do commit, com retomada automática após reinício. A competência passa por ABERTA, CALCULADA, FECHADA e PUBLICADA; reabrir exige justificativa, e as transições usam controle otimista de concorrência. O colaborador vê só as próprias folhas publicadas em `/api/eu/minhas-folhas`, identificado pelo `sub` do token.

## Persistência e histórico

Colaboradores ativos mantêm histórico dos campos pessoais alterados, com valores anteriores/novos, instante e ator; CPF e data de nascimento não são editáveis nesse fluxo. Alterações contratuais preservam a vigência anterior e abrem uma nova. Eventos de auditoria registram ator (a conta, pelo `sub`), ação, entidade, identificador, instante e, quando a operação exige, a justificativa; o Gestor de RH consulta a trilha em `/api/auditoria/eventos` e na tela "Trilha de auditoria".

Não há migrações versionadas nem rotina de backup/restauração definida nos arquivos da stack. Retenção dos dados de RH, estratégia de migração e restauração precisam ser definidas antes de operar dados reais.

## CI/CD e implantação

| Workflow                                                         | Gatilho e comportamento                                                                                                                              |
| ---------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| [ci.yml](.github/workflows/ci.yml)                               | PRs e pushes na `main`: Actionlint/ShellCheck, Compose/realm, Gitleaks, testes backend com PostgreSQL efêmero, testes e build Angular.               |
| [images.yml](.github/workflows/images.yml)                       | Reutilizável, chamado pelo CI após as validações; constrói quatro imagens em paralelo. PR valida sem publicar; push na `main` publica no GHCR.       |
| [deploy-production.yml](.github/workflows/deploy-production.yml) | Após CI bem-sucedido de push na `main` do próprio repositório, ou execução manual na branch padrão com tag SHA; aplica a revisão selecionada na VPS. |

Backend JAR e Angular compilado são artefatos da mesma execução, consumidos pelos targets `ci-runtime`, sem nova compilação. A imagem Keycloak incorpora os temas e verifica o JAR. A imagem frontend passa pelo verificador de proteções do proxy. Cada imagem publicada é a mesma já construída/verificada.

O GHCR recebe `volsung-backend`, `volsung-frontend`, `volsung-keycloak` e `volsung-openldap`, no namespace do proprietário do repositório em minúsculas, com tag `sha-<SHA completo do commit>`. PostgreSQL e `keycloak-config-cli` usam imagens externas definidas no Compose. PRs não recebem permissão de publicação; a `main` usa `GITHUB_TOKEN` com `packages: write`.

O deploy usa o environment `production` e runner com labels `self-hosted`, `linux`, `x64`, `volsung-production`. A VPS precisa de Docker/Compose, acesso ao GHCR, diretório de implantação com `.env`, rede LDAP externa e configuração operacional do Tunnel/Access.

O runner não compila imagens. Ele obtém o checkout correspondente à tag, valida o Compose, baixa as imagens, sobe bancos/LDAP/Keycloak, executa o CLI do realm , alinha as contas de demonstração (`keycloak-demo-sync`) e atualiza backend/frontend. O mount do realm aponta para esse checkout por `KEYCLOAK_CONFIG_DIRECTORY`. O workflow não usa remoção de volumes ou `--remove-orphans`.

A etapa final tenta `/health` e `/api/status` em `127.0.0.1:8080` até 12 vezes, com timeout e intervalo de 5 segundos entre tentativas, falhando se proxy/API não responderem. Deploys são serializados. Essas verificações são locais, sem testar a rota pública, Access, LDAP, Resend ou R2 de ponta a ponta.

O disparo manual aceita uma tag `sha-` com 40 caracteres hexadecimais para reaplicar uma revisão anterior e suas configurações versionadas. Esse rollback não restaura dados nem desfaz automaticamente mudanças de estado no realm, LDAP ou R2; com `reset`, a atualização também pode recriar o schema HRMS.

## Configuração

[.env.example](.env.example) é a referência de entradas do Compose. Use `.env` ignorado na raiz para desenvolvimento; na VPS, mantenha-o em `DEPLOY_DIRECTORY/.env`, fora do checkout/imagens e acessível somente aos responsáveis pela operação. Não publique a saída expandida de `docker compose config`, que pode conter segredos; use `config --quiet` para validação.

### Entradas do Compose

| Variáveis                                                                                                 | Finalidade / condição                                                                                                                                         |
| --------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `PUBLIC_APP_ORIGIN`                                                                                       | Origem HTTPS da aplicação, redirects/web origins do realm e CORS.                                                                                             |
| `KEYCLOAK_PUBLIC_URL`                                                                                     | URL HTTPS pública com `/auth`; usada pelo navegador e como base do emissor JWT.                                                                               |
| `KEYCLOAK_ADMIN_PUBLIC_ORIGIN`, `KEYCLOAK_ADMIN_PUBLIC_URL`                                               | Origem administrativa para CSP e URL administrativa com `/auth` para Keycloak. Ver pendência do Compose local.                                                |
| `LDAP_TOOLS_NETWORK`, `LDAP_ADMIN_UPSTREAM`                                                               | Rede externa existente e URL interna do phpLDAPadmin alcançável pelo Nginx.                                                                                   |
| `POSTGRES_IMAGE`, `KEYCLOAK_POSTGRES_IMAGE`                                                               | Imagens de banco; opcionais com default no Compose local e obrigatórias no de produção.                                                                       |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`                                                       | Base, usuário e senha do HRMS; senha obrigatória.                                                                                                             |
| `KEYCLOAK_POSTGRES_DB`, `KEYCLOAK_POSTGRES_USER`, `KEYCLOAK_POSTGRES_PASSWORD`                            | Base, usuário e senha do Keycloak; senha obrigatória.                                                                                                         |
| `KEYCLOAK_BOOTSTRAP_ADMIN_USERNAME`, `KEYCLOAK_BOOTSTRAP_ADMIN_PASSWORD`                                  | Bootstrap administrativo e autenticação do CLI; obrigatórios, restritos à operação.                                                                           |
| `KEYCLOAK_ADMISSION_SERVICE_CLIENT_SECRET`                                                                | Segredo compartilhado entre configuração do cliente técnico no realm e backend.                                                                               |
| `LDAP_DOMAIN`, `LDAP_ORGANIZATION`                                                                        | Base do diretório e organização; o DN declarado no realm deve permanecer coerente com o domínio.                                                              |
| `LDAP_ADMIN_PASSWORD`, `LDAP_KEYCLOAK_BIND_PASSWORD`                                                      | Senhas distintas de administração e bind restrito; obrigatórias.                                                                                              |
| `LDAP_SEED_ON_INIT`, `LDAP_SEED_PASSWORD`                                                                 | Seed opcional na primeira inicialização. Só usar dados de demonstração; a senha também é usada pelo `keycloak-demo-sync` para recriar contas do seed.         |
| `DEMO_SYNC_MODE`                                                                                          | `simular` (padrão) só lista as contas `colaborador-*` fora do seed; `aplicar` remove essas contas e recria as do seed.                                        |
| `GHCR_NAMESPACE`, `IMAGE_TAG`                                                                             | Namespace em minúsculas e tag SHA para produção. O workflow fornece a tag selecionada.                                                                        |
| `KEYCLOAK_CONFIG_DIRECTORY`                                                                               | Diretório do checkout correspondente às imagens; fornecido pelo workflow, obrigatório no Compose de produção.                                                 |
| `VOLSUNG_NOTIFICACOES_RESEND_ENABLED`                                                                     | Habilita o envio; default `false`. Sem envio disponível, efetivação falha.                                                                                    |
| `RESEND_API_KEY`, `RESEND_FROM_EMAIL`, `RESEND_FROM_NAME`                                                 | Chave secreta, remetente verificado e nome de apresentação; exigidos para envio. Nome padrão: `Volsung HRMS`.                                                 |
| `VOLSUNG_NOTIFICACOES_URL_APLICACAO`                                                                      | Link HTTPS de acesso no e-mail; Compose usa `PUBLIC_APP_ORIGIN` quando a variável não está preenchida.                                                        |
| `VOLSUNG_DOCUMENTOS_R2_ENABLED`                                                                           | Habilita armazenamento; default `false`.                                                                                                                      |
| `VOLSUNG_DOCUMENTOS_R2_ENDPOINT`, `VOLSUNG_DOCUMENTOS_R2_REGION`                                          | Endpoint S3 HTTPS do R2 e região, normalmente `auto`.                                                                                                         |
| `VOLSUNG_DOCUMENTOS_R2_BUCKET`                                                                            | Nome do bucket privado; obrigatório com R2 habilitado.                                                                                                        |
| `VOLSUNG_DOCUMENTOS_R2_ACCESS_KEY_ID`, `VOLSUNG_DOCUMENTOS_R2_SECRET_ACCESS_KEY`                          | Credenciais secretas do armazenamento; obrigatórias com R2 habilitado, somente no backend.                                                                    |
| `VOLSUNG_DOCUMENTOS_COMPENSACAO_FIXED_DELAY`                                                              | Intervalo da limpeza de objetos órfãos, default `PT5M`; reconciliador ativo somente com R2.                                                                   |
| `VOLSUNG_IA_ENABLED`                                                                                      | Habilita o assistente de IA; default `false` (a rota responde 503).                                                                                           |
| `VOLSUNG_IA_CLOUDFLARE_ACCOUNT_ID`, `VOLSUNG_IA_CLOUDFLARE_GATEWAY_ID`, `VOLSUNG_IA_CLOUDFLARE_API_TOKEN` | Conta, gateway e token do Cloudflare AI Gateway; o token é segredo, somente no backend.                                                                       |
| `VOLSUNG_IA_MODEL_ROUTE`, `VOLSUNG_IA_REQUEST_TIMEOUT`, `VOLSUNG_IA_MAX_OUTPUT_TOKENS`                    | Rota dinâmica (o modelo é escolhido nela), timeout de leitura de 1 a 45 s (default `PT30S`, abaixo dos 60 s do Nginx) e limite de saída de 128 a 4096 tokens. |

O Compose traduz `KEYCLOAK_ADMISSION_SERVICE_CLIENT_SECRET` em `VOLSUNG_KEYCLOAK_ADMIN_CLIENT_SECRET` para a API e fornece o bind LDAP ao CLI como `LDAP_BIND_PASSWORD`. Datasource, URLs internas, realm `volsung`, cliente `angular-frontend` e perfis Spring são definidos no Compose. `LDAP_DOMAIN` não substitui os DNs fixados em `volsung-realm.json`.

### GitHub Actions e VPS

| Local                          | Configuração                                                                                                                                                   |
| ------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Environment `production`       | Variable `DEPLOY_DIRECTORY`: diretório existente na VPS com o `.env` operacional.                                                                              |
| Environment `ci`               | Secret `GITLEAKS_LICENSE`, quando exigido pelo Gitleaks.                                                                                                       |
| GitHub Actions                 | `GITHUB_TOKEN` fornecido pelo GitHub; permissões diferentes para validação, publicação e leitura no deploy.                                                    |
| VPS / Cloudflare / Resend / R2 | Segredos do `.env`, runner, Tunnel, políticas Access, DNS/domínio remetente e bucket privado são preparados pelos operadores; não são criados pelos workflows. |
