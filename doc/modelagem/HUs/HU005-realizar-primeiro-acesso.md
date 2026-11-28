# HU005 – Realizar Primeiro Acesso

**Requisito:** RF003

**SENDO** Colaborador recém-admitido com senha temporária
**QUERO** Substituir a senha temporária por uma senha pessoal
**PARA** Concluir a ativação do acesso com uma credencial conhecida apenas por mim

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** A senha temporária é enviada no processo de admissão.
**Regra** Após a efetivação (HU017), o colaborador recebe as instruções por e-mail pessoal. A senha temporária não aparece na tela de RH nem na resposta da API de efetivação.

**Critério 2** A atualização da senha é obrigatória antes de utilizar o sistema.
**Regra** Depois de autenticar-se com a senha temporária, o Keycloak exige a ação de atualização da credencial. O usuário não acessa a página inicial antes de concluir essa ação.

**Critério 3** A nova senha e sua confirmação devem ser válidas.
**Regra** O Keycloak exige correspondência entre os campos e aplica a política do realm: no mínimo 12 caracteres, maiúscula, minúscula, número, caractere especial, restrições de identificador/e-mail e histórico das últimas cinco senhas.

**Critério 4** A troca ocorre no provedor de identidade, não na API de negócio.
**Regra** O frontend do Volsung não recebe nem transmite a senha temporária para uma rota Spring Boot de alteração. O fluxo utiliza a ação oficial do Keycloak integrada ao diretório de identidades.

**Critério 5** O acesso normal só continua depois da troca.
**Regra** Com a ação obrigatória concluída, a autenticação prossegue e o colaborador é direcionado à aplicação com os perfis que possui. Falha ou cancelamento mantém pendente a atualização da senha.
