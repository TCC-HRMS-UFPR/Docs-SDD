# HU044 – Gerenciar Permissões de Acesso

**Requisito:** RF020

**SENDO** Gestor de RH
**QUERO** Atribuir ou retirar perfis Gestor e Funcionário RH
**PARA** Dar acesso a quem exerce essas funções

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Consultar
**Regra** GET /api/colaboradores/{id}/perfis lê grupos Keycloak, diretos, efetivos e possibilidade de alteração.

**Critério 2** Delegar
**Regra** PUT ou DELETE /api/colaboradores/{id}/perfis/{perfil}; só Gestor e Funcionário RH, demais 403; Funcionário nunca retirado.

**Critério 3** Proteger contas
**Regra** Própria, Gestor RH, ADMIN e sem Funcionário somente consulta; só ativos aparecem.

**Critério 4** Revalidar ator
**Regra** Backend verifica conta ativa e perfil Gestor RH a cada alteração; se não, 403.

**Critério 5** Encerrar sessões e auditar
**Regra** Keycloak encerra sessões, registra ATRIBUIR_PERFIL_<PERFIL> ou REMOVER_PERFIL_<PERFIL>, inclusive quando o perfil já estava no estado pedido; novo login necessário, token emitido válido até expirar (até 300 s).
