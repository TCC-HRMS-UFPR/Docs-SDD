# HU021 – Pesquisar Competências

**Requisito:** RF013

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Listar competências da folha
**PARA** Acompanhar mês e acessar eventos e revisão

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Listar
**Regra** GET /api/fluxos-calculo/FOLHA_PAGAMENTO/competencias, mais recente primeiro; totais do upload em uso.

**Critério 2** Abrir
**Regra** POST .../competencias com ano e mês; repetida ou fluxo desabilitado 409.

**Critério 3** Excluir
**Regra** Somente Gestor RH, DELETE .../competencias/{AAAA-MM}; 409 se houver upload.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU021-pesquisar-competencias.png](../diagramas/sequencia-new/imagens/DS-HU021-pesquisar-competencias.png)
