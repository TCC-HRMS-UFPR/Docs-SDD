# HU003 – Definir Nova Senha

**Requisito:** RF002

**SENDO** Usuário que solicitou recuperação de acesso
**QUERO** Definir uma nova senha pelo link recebido no meu e-mail
**PARA** Recuperar o acesso à minha conta sem expor minhas credenciais

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Só um link de recuperação válido permite definir a senha.
**Regra** O Keycloak verifica o token de ação enviado por e-mail, com uso único e validade de dez minutos (HU002). Link expirado, inválido ou já utilizado não autoriza alterar a credencial; o usuário pode iniciar outra recuperação.

**Critério 2** Os dois campos devem estar preenchidos e conter senhas iguais.
**Regra** O formulário do Keycloak informa os erros de preenchimento ou confirmação, sem aplicar a alteração enquanto houver inconsistência.

**Critério 3** A nova senha deve obedecer à política de segurança do realm.
**Regra** O Keycloak exige pelo menos 12 caracteres, com letras maiúsculas e minúsculas, número e caractere especial, e impede o uso do identificador/e-mail e a reutilização das últimas cinco senhas conforme a política disponível na identidade federada.

**Critério 4** A troca é processada pelo serviço de identidade.
**Regra** A senha não é enviada a uma API própria do Volsung para comparação com a senha anterior. A alteração ocorre no fluxo oficial de credenciais do Keycloak, integrado ao OpenLDAP quando aplicável.

**Critério 5** A conclusão permite retornar à aplicação.
**Regra** Após o sucesso, o Keycloak confirma a redefinição e disponibiliza o retorno ao login ou à aplicação conforme o contexto da sessão; uma nova autenticação usa a senha definida.
