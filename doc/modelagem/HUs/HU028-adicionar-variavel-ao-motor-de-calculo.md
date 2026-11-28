# HU028 – Adicionar Variável ao Motor de Cálculo

**Requisito:** RF015

**SENDO** Gestor de RH
**QUERO** Criar entrada, valor de contrato ou cálculo
**PARA** Incluir verba, base ou parâmetro

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Validar nome
**Regra** Maiúsculas, números e sublinhado, começa por letra, até 100; inválido 422; repetido ativo 409.

**Critério 2** Validar expressão
**Regra** Referências #NOME, números, aritmética, comparações e ternário; ciclo, autorreferência, referência desconhecida ou construção proibida 422.

**Critério 3** Editar tabelas
**Regra** Gerar ternário encadeado, armazenar expressão e reconhecer ao reabrir; recusar limites fora de ordem ou faixa única.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU028-adicionar-variavel-ao-motor-de-calculo.png](../diagramas/sequencia-new/imagens/DS-HU028-adicionar-variavel-ao-motor-de-calculo.png)
