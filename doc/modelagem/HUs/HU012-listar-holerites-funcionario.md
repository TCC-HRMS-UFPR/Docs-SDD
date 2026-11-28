# HU012 – Listar Holerites Funcionário

**Requisito:** RF007, RF010

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Ver competências em que colaborador tem folha calculada
**PARA** Consultar holerite inclusive antes da publicação

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Listar competências
**Regra** O frontend chama GET /api/fluxos-calculo/FOLHA_PAGAMENTO/competencias e mostra as que têm 'idUploadUtilizado'. Competências sem cálculo não aparecem.

**Critério 2** Restringir acesso
**Regra** Somente RH, demais recebem 403.
