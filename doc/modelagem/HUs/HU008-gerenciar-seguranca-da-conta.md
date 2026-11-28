# HU008 – Gerenciar Segurança da Conta

**Requisito:** RF005

**SENDO** Funcionário
**QUERO** Trocar minha senha e configurar outros fatores de acesso
**PARA** Manter minha conta protegida

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Listar credenciais
**Regra** GET /api/conta/credenciais retorna identificador, tipo, rótulo e data, sem segredos.

**Critério 2** Executar ação no Keycloak
**Regra** O sistema redireciona para a ação correspondente do Keycloak (troca de senha, autenticador, chave de acesso ou remoção), exigindo que o usuário se autentique de novo, e volta para /trocar-senha ao final.

**Critério 3** Aplicar política
**Regra** Mínimo de 12 caracteres, com letra maiúscula, letra minúscula, número e caractere especial; não pode ser igual ao usuário ou ao e-mail nem a uma das 5 últimas senhas.
