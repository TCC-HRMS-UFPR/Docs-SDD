# HU024 – Revisar Cálculos, Fechar e Publicar a Folha

**Requisito:** RF013, RF018, RF019

**SENDO** Funcionário de RH (consulta) ou Gestor de RH (consulta e ações)
**QUERO** Conferir folhas e conduzir fechamento
**PARA** Liberar holerites só depois da revisão

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Exibir totais
**Regra** GET .../uploads/{id}/folhas; somar totalProventos, totalDescontos e salarioLiquido.

**Critério 2** Selecionar upload
**Regra** Gestor RH usa PUT .../competencias/{AAAA-MM}/upload-utilizado; só Calculado da competência; conflito 409. Novo envio (HU023) entra em uso; falha volta Aberta sem upload em uso, permitindo selecionar anterior.

**Critério 3** Transições
**Regra** PATCH .../competencias/{AAAA-MM}; Calculada → Fechada bloqueia envio; Fechada → Publicada libera holerites; despublicar volta Fechada; inválida ou calculando gera conflito.

**Critério 4** Reabrir
**Regra** Fechada → Calculada, justificativa de 20 a 500 caracteres sem espaços das pontas; inválida 400; auditar (HU025).

**Critério 5** Concorrência
**Regra** 409 Alteração concorrente, nada gravado.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU024-revisar-calculos-fechar-e-publicar-a-folha.png](../diagramas/sequencia-new/imagens/DS-HU024-revisar-calculos-fechar-e-publicar-a-folha.png)
