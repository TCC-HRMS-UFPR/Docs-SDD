# Volsung HRMS

[![CI](https://github.com/TCC-HRMS-UFPR/Docs-SDD/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/TCC-HRMS-UFPR/Docs-SDD/actions/workflows/ci.yml)
[![Deploy de produção](https://github.com/TCC-HRMS-UFPR/Docs-SDD/actions/workflows/deploy-production.yml/badge.svg?branch=main)](https://github.com/TCC-HRMS-UFPR/Docs-SDD/actions/workflows/deploy-production.yml)

Sistema de gestão de recursos humanos desenvolvido como TCC na UFPR, no contexto da Asgard Cloud. O projeto reúne cadastro e admissão de colaboradores, estrutura organizacional e folha de pagamento com motor de cálculo configurável.

Os badges mostram o resultado dos workflows na `main`. O CI inclui testes, builds e validação/publicação das imagens; o deploy verifica o proxy e a API na VPS. Esses resultados não substituem o acompanhamento da disponibilidade pública.

## Estado do projeto.

| Área                     | Estado no repositório                                                                                                                                                                                                |
| ------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Identidade               | Login OIDC com Keycloak/OpenLDAP, perfis de acesso, recuperação por e-mail Resend, Segurança da Conta nativa e gestão limitada de perfis; TOTP e WebAuthn.                                                           |
| Admissão                 | Lista de admissões em andamento; dados pessoais, dependentes, documentos opcionais, contrato, revisão e efetivação; identidade criada pelo Keycloak e vinculada ao colaborador, primeiro acesso enviado pelo Resend. |
| Colaboradores ativos     | Pesquisa e manutenção por RH, dependentes, histórico cadastral, vigências contratuais, configuração da folha do contrato e holerites. Organograma e "Minha equipe" para os gestores.                                 |
| Estrutura organizacional | APIs e telas de empresa, estabelecimentos, departamentos, cargos e jornadas; CNPJ numérico ou alfanumérico.                                                                                                          |
| Motor e auditoria        | Tela única do motor de cálculo (variáveis, fórmulas, editor de tabela); trilha de auditoria consultada pelo Gestor de RH.                                                                                            |
| Folha de pagamento       | Competências, importação de eventos de jornada em CSV, cálculo assíncrono, revisão, fechamento, publicação e reabertura com justificativa; holerite do colaborador com impressão em PDF pelo navegador.              |

R2 e Resend estão implementados, mas desativados por padrão. A efetivação da admissão exige Resend configurado; documentos exigem R2 para upload e download. Os requisitos estão em [doc/modelagem/requisitos.md](doc/modelagem/requisitos.md) e as histórias de usuário em [doc/modelagem/HUs/](doc/modelagem/HUs/).

## Tecnologias

- **Frontend:** Angular 21.2, TypeScript, PrimeNG, Tailwind CSS e `keycloak-angular`.
- **Backend:** Java 21, Spring Boot 4.1.1, Spring Security, Spring Data JPA, Gradle e PostgreSQL 17.
- **Identidade:** Keycloak 26.8.1, OpenLDAP e temas Volsung para login, ações de segurança e e-mail.
- **Execução e entrega:** Nginx, Docker Compose, GitHub Actions e GHCR.
- **Serviços externos:** Cloudflare para DNS, borda e acesso por Tunnel/Access; R2 para documentos privados, Resend para e-mails e ViaCEP para consulta de endereço.

Responsabilidades, rede, autenticação, integrações e implantação estão em [ARCHITECTURE.md](ARCHITECTURE.md).

## Estrutura

```text
backend/                API Spring Boot e testes
frontend/               Aplicação Angular, proxy Nginx e testes
identity/keycloak/       Realm declarativo e temas
infra/                  OpenLDAP e verificadores de infraestrutura
.github/workflows/       CI, imagens e deploy
doc/                    Requisitos, histórias, diagramas, simulações da folha, LGPD e licenças
```

## Desenvolvimento e execução

### Docker Compose

Requer Docker Engine com o plugin Compose. O frontend é compilado e servido pelo Nginx; o backend usa `bootRun` com o código montado em volume.

1. Crie o arquivo local de configuração, ignorado pelo Git:

   ```sh
   cp .env.example .env
   ```

2. Preencha as credenciais e os parâmetros de identidade/rede conforme a [referência de configuração](ARCHITECTURE.md#configuração). As origens HTTPS precisam corresponder aos hostnames usados pelo navegador e autorizados no realm.
3. Disponibilize a rede externa indicada em `LDAP_TOOLS_NETWORK` e configure `LDAP_ADMIN_UPSTREAM` para alcançar o phpLDAPadmin internamente. A stack dessa ferramenta é mantida fora deste repositório.
4. Com os pré-requisitos atendidos, valide e inicie a stack:

   ```sh
   docker compose --env-file .env config --quiet
   docker compose --env-file .env up --build
   ```

| Listener local                | Uso                                    |
| ----------------------------- | -------------------------------------- |
| `http://127.0.0.1:8080`       | Angular, `/api`, `/auth` e `/health`.  |
| `http://127.0.0.1:8081/auth/` | Origem administrativa do Keycloak.     |
| `http://127.0.0.1:8082`       | Proxy do phpLDAPadmin externo à stack. |

Esses listeners são destinos locais do proxy/Tunnel. O login usa as origens HTTPS configuradas; acessar apenas o endereço loopback não prepara os redirects OIDC. Backend, bancos, LDAP e Keycloak não publicam portas próprias no host.

**Ambiente descartável:** os dois Compose ativam `docker,reset,demo`. A cada subida o Hibernate recria o schema do HRMS e o perfil `demo` carrega os dados fictícios de `backend/src/main/resources/db/demo`; o que foi digitado antes se perde, mesmo com volume persistente. As contas do Keycloak/LDAP persistem e o serviço `keycloak-demo-sync` as alinha ao seed. Consulte as [limitações de persistência](ARCHITECTURE.md#persistência-e-histórico).

### Processos no host

Use Java 21 para o backend e Node.js 24/npm para o frontend. O Spring Boot precisa receber as variáveis de datasource e de identidade descritas em [configuração fora do Compose](ARCHITECTURE.md#execução-fora-do-compose); ele não carrega automaticamente o `.env` da raiz.

```sh
# Na pasta backend, após configurar o ambiente
sh ./gradlew bootRun
```

```sh
# Na pasta frontend
npm ci
npm start
```

O `npm start` abre o servidor Angular em `http://localhost:4200`; `proxy.conf.local.json` encaminha somente `/api` para `http://localhost:8080`. A configuração OIDC vem de `public/assets/runtime-config.json`, que aponta para o domínio público versionado. Login no servidor de desenvolvimento depende de uma origem/callback compatível no ambiente de identidade.

## Validação

Na raiz, estes verificadores usam configuração descartável, sem ler o `.env` ou iniciar serviços:

```sh
sh infra/verify-compose.sh
sh identity/keycloak/scripts/verify-realm.sh
```

```sh
# Na pasta backend, com PostgreSQL de teste e datasource configurados
sh ./gradlew test bootJar --no-daemon
```

```sh
# Na pasta frontend
npm ci
npm test -- --watch=false
npm run build
```

Os testes backend incluem persistência em PostgreSQL. Use uma base exclusiva e descartável quando habilitar `SPRING_PROFILES_ACTIVE=reset`. O [CI](.github/workflows/ci.yml) também verifica workflows, scripts shell, segredos e as imagens Docker.

## Licença

Distribuído sob a GNU General Public License versão 3 ([LICENSE](LICENSE)). As licenças das dependências e a compatibilidade com a GPLv3 estão em [doc/licencas.md](doc/licencas.md).
