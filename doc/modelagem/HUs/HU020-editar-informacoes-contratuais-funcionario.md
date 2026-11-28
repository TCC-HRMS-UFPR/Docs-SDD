# HU020 – Editar Informações Contratuais Funcionário

**Requisito:** RF010

**SENDO** RH
**QUERO** Registrar alteração no contrato ativo
**PARA** Manter cargo, lotação, jornada e remuneração sem perder situação anterior

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Restringir campos
**Regra** Cargo, departamento e remuneração só Gestor RH; demais campos ambos RH; backend 403 se violar.

**Critério 2** Abrir vigência
**Regra** PUT /api/colaboradores/{id}/contrato; encerrar anterior e preservar histórico; recusar ausência de mudança efetiva.

**Critério 3** Validar datas
**Regra** Início posterior ao início da vigência atual e não anterior à admissão; término posterior ao início.

**Critério 4** Validar faixa e ativos
**Regra** Remuneração dentro da faixa, cargo e jornada ativos.

**Critério 5** Configurar folha separadamente
**Regra** HU038.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU020-editar-informacoes-contratuais-funcionario.png](../diagramas/sequencia-new/imagens/DS-HU020-editar-informacoes-contratuais-funcionario.png)
