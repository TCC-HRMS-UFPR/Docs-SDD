# HU009 – Listar Holerites

**Requisito:** RF007

**SENDO** Funcionário
**QUERO** Ver competências em que tenho holerite publicado
**PARA** Escolher qual demonstrativo consultar

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Listar competências publicadas
**Regra** O frontend chama GET /api/eu/minhas-folhas/competencias. Ao abrir, a competência mais recente já vem selecionada.

**Critério 2** Informar ausência
**Regra** Caso a lista esteja vazia, aparece a mensagem "Nenhum holerite publicado até agora."

**Critério 3** Restringir titularidade
**Regra** Backend identifica colaborador pelo sub do token; contas não vinculadas recebem 403.

**Critério 4** Retirar despublicadas
**Regra** Competência despublicada na HU024 deixa de aparecer.
