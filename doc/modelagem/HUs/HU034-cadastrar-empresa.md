# HU034 – Cadastrar Empresa

**Requisito:** RF016

**SENDO** Gestor de RH
**QUERO** Cadastrar e manter dados fiscais e previdenciários
**PARA** Vincular estabelecimentos à empresa

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Validar
**Regra** Todos obrigatórios; CNPJ inválido 400, repetido 409.

**Critério 2** Validar limites
**Regra** RAT não negativo, até 3 dígitos inteiros e 4 decimais; FAP 0,5 a 2,0 com até 4 decimais.

**Critério 3** Gravar
**Regra** POST /api/empresas ou PUT /api/empresas/{id}; confirmar.

**Critério 4** Separar cálculo
**Regra** RAT e FAP apenas cadastrais, motor não lê e demo não calcula encargos patronais.

**Critério 5** Autorizar
**Regra** Rota e API Gestor RH.
