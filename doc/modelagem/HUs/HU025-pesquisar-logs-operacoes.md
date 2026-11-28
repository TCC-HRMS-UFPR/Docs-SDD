# HU025 – Pesquisar Logs Operações

**Requisito:** RNF003

**SENDO** Gestor de RH
**QUERO** Consultar trilha de auditoria
**PARA** Saber quem fez operação crítica e quando

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Ordenar
**Regra** GET /api/auditoria/eventos?pagina=&tamanho=, mais recente primeiro, máximo 100.

**Critério 2** Autorizar
**Regra** Somente Gestor RH; demais 403.

**Critério 3** Identificar ator
**Regra** Associar sub ao colaborador; conta técnica pelo identificador.
