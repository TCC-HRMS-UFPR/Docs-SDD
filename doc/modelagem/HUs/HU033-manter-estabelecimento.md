# HU033 – Manter Estabelecimento

**Requisito:** RF016

**SENDO** Gestor de RH
**QUERO** Corrigir nome, CNPJ ou empresa
**PARA** Manter estrutura fiel

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Abrir
**Regra** Ação da HU031 carrega dados atuais.

**Critério 2** Gravar
**Regra** PUT /api/estabelecimentos/{id}, mesmas validações; confirmar e recarregar; inexistente 404.

**Critério 3** Preservar
**Regra** Sem exclusão, departamentos referenciam estabelecimento.
