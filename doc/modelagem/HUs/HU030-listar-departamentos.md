# HU030 – Listar Departamentos

**Requisito:** RF016

**SENDO** Gestor de RH
**QUERO** Ver departamentos por nível
**PARA** Manter divisão e gestores responsáveis

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Separar níveis
**Regra** GET /api/departamentos; a tela classifica sem pai como diretoria, filho de diretoria como gerência e filho de gerência como coordenação.

**Critério 2** Filtrar
**Regra** Nome e centro de custo sem diferenciar maiúsculas.

**Critério 3** Definir equipe
**Regra** HU039 inclui departamentos sob responsabilidade e descendentes.

**Critério 4** Autorizar
**Regra** Rota Gestor RH; leitura API também Funcionário RH, escrita só Gestor RH.
