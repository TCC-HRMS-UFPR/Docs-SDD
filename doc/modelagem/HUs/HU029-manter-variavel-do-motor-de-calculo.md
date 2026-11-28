# HU029 – Manter Variável do Motor de Cálculo

**Requisito:** RF015

**SENDO** Gestor de RH
**QUERO** Alterar, renomear, excluir ou mudar obrigatoriedade
**PARA** Manter regras atualizadas

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Renomear
**Regra** PUT .../variaveis/{id} reescreve referências dependentes; REMUNERACAO não renomeia nem exclui.

**Critério 2** Excluir logicamente
**Regra** DELETE .../variaveis/{id}; dependência ativa 409; encerrar valores contratuais; preservar folhas.

**Critério 3** Obrigatoriedade
**Regra** PATCH .../variaveis/{id}/obrigatoriedade só entradas; obrigatória ausente falha, opcional zero.

**Critério 4** Aplicar futuramente
**Regra** Folhas antigas mantêm valores, novo cálculo no próximo envio.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU029-manter-variavel-do-motor-de-calculo.png](../diagramas/sequencia-new/imagens/DS-HU029-manter-variavel-do-motor-de-calculo.png)
