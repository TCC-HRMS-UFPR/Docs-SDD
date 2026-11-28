# HU031 – Pesquisar Estabelecimentos

**Requisito:** RF016

**SENDO** Gestor de RH
**QUERO** Ver estabelecimentos e localizar um
**PARA** Manter unidades vinculadas aos departamentos

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Listar
**Regra** GET /api/estabelecimentos e GET /api/empresas; CNPJ formatado.

**Critério 2** Filtrar
**Regra** Nome sem diferenciar maiúsculas ou dígitos CNPJ; informar ausência.

**Critério 3** Autorizar
**Regra** Rota Gestor RH; leitura de estabelecimentos também Funcionário RH; escrita e empresas só Gestor RH.
