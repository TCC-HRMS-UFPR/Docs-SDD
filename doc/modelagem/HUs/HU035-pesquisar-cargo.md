# HU035 – Pesquisar Cargo

**Requisito:** RF017

**SENDO** Gestor de RH
**QUERO** Consultar catálogo de cargos
**PARA** Conferir faixas e ativos

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Listar
**Regra** GET /api/cargos, ativos e inativos, valores em reais.

**Critério 2** Filtrar
**Regra** Título e CBO sem diferenciar maiúsculas; informar ausência.

**Critério 3** Separar permissão
**Regra** Perfis Keycloak (HU044), cargo não concede perfil.

**Critério 4** Autorizar
**Regra** Rota Gestor RH; leitura também Funcionário RH, escrita Gestor RH.
