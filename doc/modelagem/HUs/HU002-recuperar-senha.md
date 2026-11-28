# HU002 – Recuperar senha

**Requisito:** RF002

**SENDO** usuário deslogado
**QUERO** solicitar recuperação por e-mail
**PARA** redefinir minha senha com segurança

**TELA:** imagem na especificação técnica.

Fluxo e critérios de aceitação: Na autenticação por senha, “Esqueceu sua senha?” abre o formulário do Keycloak.

1. O usuário informa seu nome de usuário ou e-mail pessoal de acesso e confirma.
2. A resposta é neutra para conta inexistente, inativa ou existente; não expõe e-mails associados ou estado da conta.
3. Para uma conta elegível, Keycloak envia pelo SMTP TLS do Resend um link de uso único com validade de dez minutos.
4. O link abre o formulário Volsung de atualização de senha.
5. Senha nova e confirmação devem corresponder. Keycloak aplica comprimento e complexidade; histórico federado é aplicado pelo OpenLDAP. Erros aparecem junto ao formulário.
6. Link inválido, expirado ou já utilizado não permite outra troca. O usuário pode solicitar um novo link.
7. Após concluir, o fluxo confirma a alteração e oferece retorno à aplicação/login conforme o contexto da sessão.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU002-recuperar-senha.png](../diagramas/sequencia-new/imagens/DS-HU002-recuperar-senha.png)
