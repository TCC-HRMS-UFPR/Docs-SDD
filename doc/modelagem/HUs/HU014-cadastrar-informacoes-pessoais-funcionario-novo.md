# HU014 – Cadastrar Informações Pessoais Funcionário Novo

**Requisito:** RF009

**SENDO** RH
**QUERO** Preencher identificação e endereço no primeiro passo da admissão
**PARA** Iniciar onboarding e estruturar cadastro

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Validar preenchimento
**Regra** Todos obrigatórios exceto complemento, RG e telefone; validar CPF matematicamente e disponibilidade em GET /api/admissoes/disponibilidade-cpf. CPF já cadastrado ou admissão não cancelada impede avanço.

**Critério 2** Consultar CEP
**Regra** Com oito dígitos consultar ViaCEP; preencher logradouro, bairro, cidade e UF em leitura; se falhar, avisar e permitir edição manual.

**Critério 3** Cancelar
**Regra** Confirmar cancelamento, preservar registro cancelado e voltar à lista /rh/admissoes; continuar ou cancelar em andamento; mesmo CPF reabre cancelada.

**Critério 4** Preservar progresso
**Regra** Salvar na API antes de avançar; admissão em andamento com ID para dependentes, documentos e contrato.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU014-cadastrar-informacoes-pessoais-funcionario-novo.png](../diagramas/sequencia-new/imagens/DS-HU014-cadastrar-informacoes-pessoais-funcionario-novo.png)
