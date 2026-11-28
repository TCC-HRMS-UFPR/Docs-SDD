# HU042 – Manter Jornadas de Trabalho

**Requisito:** RF016

**SENDO** Gestor de RH
**QUERO** Cadastrar, alterar e inativar jornadas
**PARA** Vincular carga horária cadastrada ao contrato

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Listar
**Regra** GET /api/jornadas-trabalho, ativas e inativas; filtrar descrição sem diferenciar maiúsculas.

**Critério 2** Validar
**Regra** Descrição e cargas obrigatórias; horas inteiras positivas; decimal 400.

**Critério 3** Gravar
**Regra** POST /api/jornadas-trabalho ou PUT /api/jornadas-trabalho/{id}, confirmar.

**Critério 4** Aplicar
**Regra** A admissão (HU016) e a edição de contrato (HU020) listam só as jornadas ativas; na edição, a jornada atual do contrato aparece mesmo inativa, com o rótulo "(inativa)". Jornadas não são excluídas.

**Critério 5** Autorizar
**Regra** Rota Gestor RH; leitura também Funcionário RH; escrita Gestor RH.
