# HU010 – Consultar Holerite

**Requisito:** RF007

**SENDO** Funcionário
**QUERO** Ver detalhe do meu holerite de uma competência
**PARA** Conferir proventos, descontos e líquido e guardar PDF

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Exibir rubricas calculadas
**Regra** GET /api/eu/minhas-folhas/competencias/{AAAA-MM}; um holerite por contrato, sem rubricas zeradas.

**Critério 2** Proteger dados
**Regra** Sem CPF, endereço ou dados bancários. Cabeçalho institucional pelo organograma; se não confirmado, nome da conta, matrícula e competência.

**Critério 3** Imprimir
**Regra** Navegador permite salvar PDF, sem menu, cabeçalho do sistema ou assistente.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU010-consultar-holerite.png](../diagramas/sequencia-new/imagens/DS-HU010-consultar-holerite.png)
