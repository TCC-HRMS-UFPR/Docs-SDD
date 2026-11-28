# Tratamento de dados pessoais (LGPD)

Este documento descreve como o Volsung trata dados pessoais e onde cada medida está no código, conforme a Resolução 01/2025-TADS (art. 2º). Referência: [Lei nº 13.709/2018 (LGPD)](https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm), consultada em 21/11/2026.

Todos os ambientes usam somente dados fictícios, e o banco do HRMS é recriado com o seed de demonstração a cada subida.

## 1. Dados tratados

| Categoria | Dados | Finalidade | Onde fica |
| --- | --- | --- | --- |
| Cadastro do colaborador | Nome, CPF, data de nascimento, sexo, estado civil, RG, e-mail pessoal, telefone, endereço | Admissão e gestão do vínculo | `colaboradores` (`modulo/colaboradores/model/Colaborador.java`) |
| Dependentes | Nome, CPF, data de nascimento, parentesco, indicação para IRRF e salário-família | Dedução do IRRF e benefícios | `dependentes` |
| Contrato | Matrícula, cargo, departamento, jornada, tipo, remuneração e histórico de vigências | Execução do contrato de trabalho e cálculo da folha | `contratos_trabalho`, `alteracoes_contratuais` |
| Folha | Entradas do mês, valores por contrato, valores calculados e totais | Pagamento e holerite | tabelas do módulo `folha_pagamento` |
| Documentos de admissão | Arquivos PDF, JPEG ou PNG (até 10 MB); no banco, só metadados e checksum | Conferência da admissão | binário no Cloudflare R2 privado; metadados em `documentos_admissao` (`DocumentoAdmissaoService`) |
| Foto | Imagem normalizada para PNG | Identificação no organograma | R2; no banco, só a versão (`FotoColaboradorService`) |
| Conta de acesso | E-mail, nome, senha (no LDAP), segundo fator e chaves de acesso | Autenticação | Keycloak e OpenLDAP; o HRMS guarda só o id da conta (`colaboradores.identidade_id`) |
| Auditoria | Conta que agiu, ação, registro, data e hora, justificativa | Rastreabilidade (RNF003) | `eventos_auditoria`; alterações pessoais com antes e depois em `historicos_cadastrais_colaborador` |

O tipo de documento "Exame admissional" pode conter dado de saúde, que a LGPD trata como dado pessoal sensível (art. 5º, II).

## 2. Base legal

- Cadastro, contrato, dependentes e documentos: execução do contrato de trabalho (art. 7º, V).
- Folha, IRRF, INSS e FGTS: cumprimento de obrigação legal (art. 7º, II).
- Auditoria e segurança da conta: cumprimento de obrigação legal (art. 7º, II), pelo dever de segurança do art. 46.

## 3. Necessidade e minimização (art. 6º, III)

| Medida | Evidência |
| --- | --- |
| O organograma usa um DTO institucional próprio, sem CPF, contato, endereço ou salário. | `OrganogramaResponse` (`modulo/colaboradores/DTO`) |
| A lista de colaboradores do RH e o painel de cada colaborador mostram o CPF mascarado, inclusive o dos dependentes. | `ColaboradorAtivoResumoResponse.cpfMascarado`; `features/funcionarios/rh` |
| A lista de admissões em andamento mostra só o nome. | `AdmissaoEmAndamentoResponse` |
| O holerite mostra empresa, cargo, departamento, matrícula e nome, sem CPF nem endereço. | `frontend/src/app/features/folha/holerite.html`; teste em `meus-holerites.spec.ts` |
| As folhas do próprio colaborador não ficam em cache. | `Cache-Control: no-store` em `MinhasFolhasController` |
| "Minha equipe" mostra só nome, cargo, departamento e estabelecimento. | `features/funcionarios/equipe/equipe.ts` |
| Rubricas zeradas não aparecem no holerite. | `holerite.ts` |

## 4. Controle de acesso e segurança (art. 6º, VII, e art. 46)

| Medida | Evidência |
| --- | --- |
| Login pelo Keycloak com Authorization Code e PKCE; e-mail e senha na mesma tela, com mensagem de erro única para usuário ou senha inválidos. A API valida emissor, assinatura e audiência do token. | `SecurityConfiguration`, `volsung-realm.json`, `ARCHITECTURE.md` |
| Toda rota de negócio exige perfil no servidor (`@PreAuthorize`). A rota de credenciais exige só autenticação e devolve dados da própria conta. | controllers dos módulos; `SegurancaContaController` |
| O colaborador logado é identificado pelo id da conta (`sub`), nunca por um identificador enviado pela tela. | `ColaboradorAutenticadoResolver`; testes em `ColaboradorAutenticadoResolverIntegrationTest` |
| Senha com 12 caracteres ou mais, maiúscula, minúscula, número e caractere especial, sem repetir as 5 últimas; autenticador e passkey opcionais. | `identity/keycloak/config/volsung-realm.json` (`passwordPolicy`) |
| Perfis delegados não são herdados por contas novas com o mesmo usuário. | `overlay refint` e limpeza no `infra/openldap/entrypoint.sh` |
| Segredos só por variável de ambiente; o repositório tem apenas `.env.example`. | `docker-compose*.yml`, `.env.example` |
| PostgreSQL e OpenLDAP ficam só em redes internas do Compose (`data`, `identity`); nenhum serviço além do proxy publica portas, e o proxy só em `127.0.0.1`. | `docker-compose.production.yml` |
| Erros da API não expõem stack trace. | `ApiExceptionHandler` (Problem Details) |
| O assistente de IA recusa mensagens com CPF, e-mail ou telefone e não registra as requisições. | `AssistenteService.validarPrivacidade`; `CloudflareAssistenteGateway` |

## 5. Prestação de contas (art. 6º, X)

- A trilha de auditoria registra as operações críticas, com o nome de quem agiu, e pode ser consultada pelo Gestor de RH (`GET /api/auditoria/eventos`, tela "Trilha de auditoria").
- A reabertura de uma folha fechada exige justificativa, guardada no evento (`CompetenciaService.reabrir`).
- Alterações de dados pessoais guardam os valores anteriores, os novos e quem alterou (`historicos_cadastrais_colaborador`).

## 6. Limitações

- **Retenção e exclusão:** não há prazo de guarda, anonimização nem exclusão de dados; os registros ficam até o próximo reset do ambiente.
- **Direitos do titular:** o colaborador consulta os próprios holerites e o organograma, mas a correção de cadastro é feita pelo RH; não há canal próprio para pedido de exclusão.
- **Backup:** o banco é recriado a cada deploy (`create-drop`), por isso não há rotina de backup e restauração.
- **Assistente de IA:** quando consultado a partir de um contrato, envia ao provedor (Cloudflare AI Gateway) os valores do contrato, inclusive a remuneração, sem o identificador do contrato. Vem desabilitado por padrão.
- **Dados sensíveis:** o exame admissional é tratado como os demais documentos, em armazenamento privado e com acesso restrito ao RH.
- **Auditoria:** não registra IP nem navegador; valores anteriores e novos são guardados para o cadastro pessoal e para as vigências contratuais.
- **Operadores:** Cloudflare (R2, AI Gateway e Tunnel) e Resend atuam como operadores dos dados tratados pelo sistema.
