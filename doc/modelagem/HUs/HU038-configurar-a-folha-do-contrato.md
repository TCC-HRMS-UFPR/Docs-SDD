# HU038 – Configurar a Folha do Contrato

**Requisito:** RF012

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Informar valores contratuais e associar cálculos específicos
**PARA** Calcular folha por completo

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Apontar faltantes
**Regra** Contratuais sem rubrica e sem valor exceto REMUNERACAO aparecem no aviso; motor pula cálculo e dependentes. Rubricadas são benefícios opcionais.

**Critério 2** Preservar histórico
**Regra** PATCH .../entradas-contratuais/{id}; se usado, encerrar linha antiga e criar outra, folhas antigas preservadas.

**Critério 3** Confirmar remoção
**Regra** Listar dependências diretas e indiretas e confirmar; sem dependência remove direto.

**Critério 4** Remover associação
**Regra** DELETE .../associacoes-calculo/{id}, deixa de calcular em próximos uploads.

**Critério 5** Autorizar
**Regra** Somente RH, demais 403.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU038-configurar-a-folha-do-contrato.png](../diagramas/sequencia-new/imagens/DS-HU038-configurar-a-folha-do-contrato.png)
