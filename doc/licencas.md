# Licença do projeto e das dependências

O código do Volsung é distribuído sob a **GNU General Public License versão 3** (arquivo `LICENSE` na raiz, texto oficial de https://www.gnu.org/licenses/gpl-3.0.txt), como pede a Resolução 01/2025-TADS (art. 4º, § 3º, e art. 5º).

Levantamento de 21/11/2026, feito a partir das dependências diretas: `package.json` de cada pacote instalado (frontend e tema do Keycloak) e POM no cache do Gradle (backend).

## Compatibilidade com a GPLv3

| Licença | Situação | Fonte |
| --- | --- | --- |
| MIT (Expat) | Compatível | [FSF, lista de licenças](https://www.gnu.org/licenses/license-list.en.html) |
| BSD de 2 cláusulas | Compatível | FSF, lista de licenças |
| Apache 2.0 | Compatível com a GPLv3 (não com a GPLv2) | [Apache Software Foundation](https://www.apache.org/licenses/GPL-compatibility.html) |
| LGPL 2.1 | Compatível; pode ser combinada a uma obra GPLv3 | [FSF, perguntas frequentes](https://www.gnu.org/licenses/gpl-faq.en.html) |
| 0BSD | Compatível; permissiva, sem condições de redistribuição | [Open Source Initiative](https://opensource.org/license/0bsd) |

A obra combinada sai sob a GPLv3, mantendo os avisos de licença de cada dependência.

## Backend (Gradle)

| Dependência | Versão | Licença |
| --- | --- | --- |
| Spring Boot (starters web, data-jpa, validation, security-oauth2-resource-server) | 4.1.1 | Apache 2.0 |
| Spring Framework (`spring-core`) | 7.0.9 | Apache 2.0 |
| Spring Security | 7.1.1 | Apache 2.0 |
| Hibernate ORM | 7.4.5.Final | Apache 2.0 |
| Jackson (`jackson-databind`) | 3.1.5 | Apache 2.0 |
| PostgreSQL JDBC | 42.7.13 | BSD-2-Clause |
| MapStruct | 1.5.5.Final | Apache 2.0 |
| Lombok e `lombok-mapstruct-binding` (só em compilação) | 1.18.46 / 0.2.0 | MIT |
| AWS SDK para Java (S3, usado com o R2) | 2.25.11 | Apache 2.0 (POM pai `aws-sdk-java-pom`) |
| Resend Java | 4.11.0 | MIT |
| JGraphT | 1.5.2 | LGPL 2.1 ou EPL 2.0, à escolha; usada sob a LGPL 2.1 |

As dependências de teste (`spring-boot-starter-test`, `spring-security-test`, JUnit) não vão para o artefato distribuído.

## Frontend (npm)

| Dependência | Versão | Licença |
| --- | --- | --- |
| Angular (`core`, `common`, `compiler`, `forms`, `platform-browser`, `router`, `cdk`) | 21.2 | MIT |
| PrimeNG | 21.1.9 | MIT (versão comunitária, conforme `LICENSE.md` do pacote) |
| `@primeuix/themes`, `primeicons` | 2.0.3 / 7.0.0 | MIT |
| `keycloak-angular` | 21.0.0 | MIT |
| `keycloak-js` | 26.1.0 | Apache 2.0 |
| RxJS | 7.8.2 | Apache 2.0 |
| `tslib` | 2.8.1 | 0BSD |
| `@dagrejs/graphlib` | 4.0.7 | MIT |
| Foblex Flow e pacotes auxiliares (`@foblex/*`) | 19.3.0 e outros | MIT |

Ferramentas de desenvolvimento (Angular CLI e build, Tailwind CSS, PostCSS, Vitest, jsdom, Prettier) são MIT, e o TypeScript é Apache 2.0; nenhuma delas vai para o pacote publicado.

## Tema do Keycloak (`identity/keycloak/theme`)

Keycloakify 11.15.3 e `@keycloakify/angular` 21.1.5 (MIT), Angular 21.2 (MIT), RxJS (Apache 2.0), `tslib` (0BSD); ferramentas de build MIT e TypeScript (Apache 2.0).

## Imagens de terceiros

Os programas abaixo rodam em containers separados, lado a lado com o Volsung (agregação), e não são combinados ao código do projeto.

| Imagem | Uso | Licença |
| --- | --- | --- |
| PostgreSQL 17.8 | Banco do HRMS e do Keycloak | PostgreSQL License |
| Keycloak 26.8.1 | Identidade e login | Apache 2.0 |
| `keycloak-config-cli` 6.5.1 | Importação do realm | Apache 2.0 |
| OpenLDAP (`slapd` do Ubuntu 26.04) | Diretório de usuários | OpenLDAP Public License 2.8 |
| Nginx 1.31.3 | Proxy e frontend | BSD-2-Clause |
| Eclipse Temurin 21 | Execução da API | GPLv2 com Classpath Exception |
| Node.js 24 | Somente no build do frontend e do tema | MIT |
