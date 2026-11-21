# Tratamento de dados pessoais (LGPD)

Este documento mostra como o Volsung trata dados pessoais e onde isso está no código, como pede a Resolução 01/2025-TADS (art. 2º). Ele não declara o sistema "em conformidade": registra o que foi implementado, o que depende de validação com o orientador e o que falta. Referência: [Lei nº 13.709/2018 (LGPD)](https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm), consultada em 21/11/2026.

Situação em 21/11/2026, com base no repositório. Todos os ambientes usam só dados fictícios (D-04), e o banco do HRMS é recriado com o seed de demonstração a cada subida (D-08).

## 1. Dados tratados

| Categoria | Dados | Finalidade | Onde fica |
| --- | --- | --- | --- |
| Cadastro do colaborador | Nome, CPF, data de nascimento, sexo, estado civil, RG, e-mail pessoal, telefone, endereço | Admissão e gestão do vínculo | `colaboradores` (`modulo/colaboradores/model/Colaborador.java`) |
| Dependentes | Nome, CPF, data de nascimento, parentesco, indicação para IRRF e salário-família | Dedução do IRRF e benefícios | `dependentes` |
| Contrato | Matrícula, cargo, departamento, jornada, tipo, remuneração e histórico de vigências | Execução do contrato de trabalho e cálculo da folha | `contratos_trabalho`, `alteracoes_contratuais` |
| Folha | Entradas do mês, valores por contrato, valores calculados e totais | Pagamento e holerite | tabelas do módulo `folha_pagamento` |
| Documentos de admissão | Arquivos PDF, JPEG ou PNG (até 10 MiB); no banco, só metadados e checksum | Conferência da admissão | binário no Cloudflare R2 privado; metadados em `documentos_admissao` (`DocumentoAdmissaoService`) |
| Foto | Imagem normalizada para PNG | Identificação no organograma | R2; no banco, só a versão (`FotoColaboradorService`) |
| Conta de acesso | E-mail, nome, senha (no LDAP), segundo fator e chaves de acesso | Autenticação | Keycloak e OpenLDAP; o HRMS guarda só o id da conta (`colaboradores.identidade_id`) |
| Auditoria | Conta que agiu, ação, registro, data e hora, justificativa | Rastreabilidade (RNF004) | `eventos_auditoria`; alterações pessoais com antes e depois em `historicos_cadastrais_colaborador` |

Ponto de atenção: o tipo de documento "Exame admissional" pode conter dado de saúde, que a LGPD trata como dado pessoal sensível (art. 5º, II). O sistema não faz nada específico para essa categoria.

## 2. Base legal pretendida (a validar com o orientador)

- Cadastro, contrato, dependentes e documentos: execução do contrato de trabalho (art. 7º, V).
- Folha, IRRF, INSS e FGTS: cumprimento de obrigação legal (art. 7º, II).
- Auditoria e segurança da conta: a definir com o orientador.

Nenhuma dessas bases foi validada formalmente. Como o sistema só trata dados fictícios, a escolha não tem efeito prático hoje, mas precisa ser feita antes de qualquer uso real.

## 3. Necessidade e minimização (art. 6º, III)

| Medida | Evidência |
| --- | --- |
| O organograma usa um DTO institucional próprio, sem CPF, contato, endereço ou salário. | `OrganogramaResponse` (`modulo/colaboradores/DTO`) |
| A lista de colaboradores do RH mostra o CPF mascarado. | `ColaboradorAtivoResumoResponse.cpfMascarado` |
| O holerite mostra empresa, cargo, departamento, matrícula e nome, sem CPF nem endereço. | `frontend/src/app/features/folha/holerite.html`; teste em `meus-holerites.spec.ts` |
| As folhas do próprio colaborador não ficam em cache. | `Cache-Control: no-store` em `MinhasFolhasController` |
| "Minha equipe" mostra só nome, cargo, departamento e estabelecimento. | `features/funcionarios/equipe/equipe.ts` |
| Rubricas zeradas não aparecem no holerite. | `holerite.ts` |

## 4. Controle de acesso e segurança (art. 6º, VII, e art. 46)

| Medida | Evidência |
| --- | --- |
| Login pelo Keycloak com Authorization Code e PKCE; a API valida emissor, assinatura e audiência do token. | `SecurityConfiguration`, `ARCHITECTURE.md` |
| Toda rota de negócio exige perfil no servidor (`@PreAuthorize`). A rota de credenciais exige só autenticação e devolve dados da própria conta. | controllers dos módulos; `SegurancaContaController` |
| O colaborador logado é identificado pelo id da conta (`sub`), nunca por um identificador enviado pela tela. | `ColaboradorAutenticadoResolver`; testes em `ColaboradorAutenticadoResolverIntegrationTest` |
| Senha com 12 caracteres ou mais, maiúscula, minúscula, número e caractere especial, sem repetir as 5 últimas; autenticador e passkey opcionais. | `identity/keycloak/config/volsung-realm.json` (`passwordPolicy`) |
| Perfis delegados não são herdados por contas novas com o mesmo usuário. | `overlay refint` e limpeza no `infra/openldap/entrypoint.sh` (A-25) |
| Segredos só por variável de ambiente; o repositório tem apenas `.env.example`. | `docker-compose*.yml`, `.env.example` |
| PostgreSQL e OpenLDAP ficam só em redes internas do Compose (`data`, `identity`); nenhum serviço além do proxy publica portas, e o proxy só em `127.0.0.1`. | `docker-compose.production.yml` |
| Erros da API não expõem stack trace. | `ApiExceptionHandler` (Problem Details) |
| O assistente de IA recusa mensagens com CPF, e-mail ou telefone e não registra as requisições. | `AssistenteService.validarPrivacidade`; `CloudflareAssistenteGateway` |

## 5. Prestação de contas (art. 6º, X)

- A trilha de auditoria registra as operações críticas e pode ser consultada pelo Gestor de RH (`GET /api/auditoria/eventos`, tela "Trilha de auditoria").
- A reabertura de uma folha fechada exige justificativa, guardada no evento (`CompetenciaService.reabrir`).
- Alterações de dados pessoais guardam os valores anteriores e os novos (`historicos_cadastrais_colaborador`).

## 6. Lacunas conhecidas

- **Retenção e exclusão:** não há prazo de guarda, anonimização nem exclusão de dados. Colaboradores e documentos ficam até o próximo reset do ambiente.
- **Direitos do titular:** não há canal para o colaborador consultar, corrigir ou pedir a exclusão dos próprios dados (o autoatendimento de cadastro saiu do escopo, D-16).
- **Backup:** não há rotina de backup e restauração; com `create-drop`, os dados somem a cada deploy, o que só é aceitável porque são fictícios.
- **Assistente de IA:** quando habilitado e consultado sobre um contrato real, envia a remuneração desse contrato ao provedor externo (Cloudflare AI Gateway) (`ContextoAssistenteService`). Está desabilitado por padrão e só seria aceitável com dados fictícios.
- **Dados sensíveis:** documentos como o exame admissional não têm controle específico.
- **Auditoria:** não registra IP nem navegador e não guarda valores anteriores e novos fora do cadastro pessoal (RNF004, D-20).
- **Operador de dados:** o uso de Cloudflare (R2, AI Gateway, Tunnel) e Resend envolve terceiros; contratos e localização dos dados não foram avaliados.
