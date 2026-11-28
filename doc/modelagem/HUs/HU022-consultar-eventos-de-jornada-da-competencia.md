# HU022 – Consultar Eventos de Jornada da Competência

**Requisito:** RF011

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Ver envios de eventos de uma competência
**PARA** Saber o que foi enviado, por quem, resultado e falhas

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Listar
**Regra** GET .../competencias/{AAAA-MM}/uploads, mais recente primeiro; detalhe GET .../uploads/{id}.

**Critério 2** Bloquear novos envios
**Regra** Fechada ou Publicada só consulta.

**Critério 3** Interpretar ausência
**Regra** Entrada opcional ausente aparece como traço e vale zero; obrigatória ausente pode causar falha.
