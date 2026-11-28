# HU032 – Cadastrar Estabelecimento

**Requisito:** RF016

**SENDO** Gestor de RH
**QUERO** Cadastrar novo estabelecimento
**PARA** Vincular departamentos e colaboradores

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Validar
**Regra** Todos obrigatórios; CNPJ numérico ou alfanumérico; o backend remove a pontuação e converte para maiúsculas antes de validar; inválido 400.

**Critério 2** Gravar
**Regra** POST /api/estabelecimentos com nomeEstabelecimento, cnpj, empresaId; fechar modal, recarregar e confirmar; empresa inexistente 404.

**Critério 3** Impedir duplicidade
**Regra** Os dígitos verificadores são conferidos na tela e no backend (cada caractere vale o código ASCII menos 48). CNPJ já cadastrado: 409, com a mensagem "Já existe um estabelecimento com este CNPJ." dentro do modal.
