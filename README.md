# Volsung

<p align="center">
  <strong>Gestão de pessoas com segurança, rastreabilidade e privacidade por padrão.</strong><br />
  Projeto acadêmico de um sistema de gestão de recursos humanos focado em folha de pagamento.
</p>

<p align="center">
  <a href="#visão-geral">Visão geral</a> ·
  <a href="#começando-localmente">Começando</a> ·
  <a href="#arquitetura">Arquitetura</a> ·
  <a href="#documentação">Documentação</a>
</p>

## Visão geral

O Volsung é um HRMS (*Human Resources Management System*) voltado à gestão de pessoas e folha de pagamento. A proposta reúne, de forma progressiva, funcionalidades para colaboradores, gestores e equipes de RH, como cadastro e histórico funcional, férias, holerites, estrutura organizacional e processamento de folha.

Por tratar dados pessoais e potencialmente sensíveis, o projeto adota como princípios:

- controle de acesso no servidor, com o menor privilégio necessário;
- proteção de dados e privacidade em conformidade com a LGPD;
- rastreabilidade de operações críticas;
- integridade dos dados e manutenção simples;
- interfaces acessíveis e responsivas.

Os requisitos funcionais e não funcionais são a fonte de verdade para o escopo do produto. Consulte a [especificação de requisitos](doc/modelagem/requisitos.md) para os detalhes e o estado de cada requisito.

## Arquitetura

A arquitetura prevista separa claramente interface, regras de negócio, identidade e persistência:

| Camada | Tecnologia / responsabilidade |
| --- | --- |
| Interface web | Angular |
| API e regras de negócio | Java 21 e Spring Boot |
| Persistência | PostgreSQL |
| Identidade | Keycloak integrado ao OpenLDAP |
| Borda | Cloudflare, firewalls e Nginx |
| Execução | Docker e Docker Compose |
| Entrega contínua | GitHub Actions e GitHub Container Registry (GHCR) |

O detalhamento das responsabilidades, fluxos de autenticação e operação está em [ARCHITECTURE.md](ARCHITECTURE.md).

## Estrutura do repositório

```text
├── backend/                 # API Spring Boot
├── frontend/                # Aplicação Angular
├── identity/keycloak/       # Realm como código e tema de autenticação
├── doc/modelagem/           # Requisitos, histórias de usuário e diagramas
├── ARCHITECTURE.md          # Arquitetura e diretrizes operacionais
├── CONTRIBUTORS.md          # Pessoas colaboradoras
└── docker-compose.yml       # Ambiente de desenvolvimento local
```

## Começando localmente

### Pré-requisitos

- Docker Engine com o plugin Docker Compose;
- opcionalmente, Java 21 para executar o backend fora de containers;
- opcionalmente, Node.js e npm para executar o frontend fora de containers.

### Com Docker Compose

Na raiz do repositório, execute:

```bash
docker compose up --build
```

O ambiente atual é descartável: o perfil `reset` cria as tabelas no PostgreSQL ao iniciar o backend e as remove ao encerrá-lo.

O Compose de produção também ativa o perfil `reset` nesta fase, por decisão temporária do projeto. Portanto, todo restart ou deploy elimina os dados das tabelas;

A tela inicial consulta `GET /api/status` para indicar o estado da conexão com o backend.

Com os serviços em execução, os endereços locais são:

| Serviço | Endereço |
| --- | --- |
| Frontend | <http://localhost:4200> |
| Backend | <http://localhost:8080> |

Para encerrar os serviços iniciados no terminal, use `Ctrl+C`.

### Sem containers

Os comandos abaixo correspondem aos scripts e wrappers já presentes no repositório. Para o backend funcionar fora do Compose, forneça uma instância PostgreSQL e as variáveis de datasource. Para recriar o schema a cada execução, habilite também o perfil `reset`.

```bash
# Backend
cd backend
export SPRING_PROFILES_ACTIVE=reset
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/hrms
export SPRING_DATASOURCE_USERNAME=hrms
export SPRING_DATASOURCE_PASSWORD='<senha-local>'
sh ./gradlew bootRun

# Frontend (em outro terminal)
cd frontend
npm install
npm start
```

## Validação

```bash
# Valida a configuração do ambiente local
docker compose config --quiet

# Backend
cd backend
SPRING_PROFILES_ACTIVE=reset \\
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/hrms \\
SPRING_DATASOURCE_USERNAME=hrms \\
SPRING_DATASOURCE_PASSWORD='<senha-local>' \\
sh ./gradlew test

# Frontend
cd frontend
npm test
npm run build
```

## Documentação

- [Arquitetura](ARCHITECTURE.md)
- [Requisitos](doc/modelagem/requisitos.md)
- [Histórias de usuário](doc/modelagem/HUs/)
- [Diagramas](doc/modelagem/diagramas/)
- [Colaboradores](CONTRIBUTORS.md)
