# HU016 – Cadastrar Informações Contratuais Funcionário Novo

**Requisito:** RF009

**SENDO** RH
**QUERO** Informar cargo, departamento, jornada, tipo, datas e remuneração
**PARA** Deixar contrato pronto para revisão e efetivação

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Validar obrigatórios
**Regra** Cargo, departamento, jornada, tipo, admissão e remuneração positiva com até duas casas.

**Critério 2** Validar faixa
**Regra** Remuneração dentro da faixa do cargo, backend recusa 400.

**Critério 3** Validar datas
**Regra** Admissão posterior ao nascimento; término posterior à admissão, comparação por calendário.

**Critério 4** Validar ativos
**Regra** Cargo ou jornada inativados são recusados 400.

**Critério 5** Salvar
**Regra** PUT /api/admissoes/{id}/contrato antes da HU017; valores da folha só após efetivação (HU038).

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU016-cadastrar-informacoes-contratuais-funcionario-novo.png](../diagramas/sequencia-new/imagens/DS-HU016-cadastrar-informacoes-contratuais-funcionario-novo.png)
