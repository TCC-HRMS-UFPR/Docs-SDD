# HU040 – Cadastrar Departamento

**Requisito:** RF016

**SENDO** Gestor de RH
**QUERO** Cadastrar diretoria, gerência ou coordenação
**PARA** Montar estrutura organizacional

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Validar
**Regra** Nome, centro de custo, estabelecimento e superior quando aplicável; avisar se não houver superior disponível.

**Critério 2** Validar estabelecimento
**Regra** Pai do mesmo estabelecimento, 400 se diferente.

**Critério 3** Validar gestor
**Regra** GET /api/colaboradores, só ativos; inativo 400.

**Critério 4** Gravar
**Regra** POST /api/departamentos com nomeDepartamento, centroCusto, estabelecimentoId, departamentoPaiId, gestorResponsavelId; confirmar e recarregar.
