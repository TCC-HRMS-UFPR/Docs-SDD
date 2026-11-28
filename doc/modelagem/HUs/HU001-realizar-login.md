# HU001 – Realizar Login

**Requisito:** RF001

**SENDO** Usuário deslogado
**QUERO** Realizar login
**PARA** Acessar o sistema com meu perfil de acesso

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Não deve prosseguir com qualquer um dos campos (ou ambos) vazio
**Regra** Com o campo "E-mail pessoal" ou "Senha" vazio, o Keycloak não autentica e mostra a mensagem de erro no próprio formulário, sem indicar se a conta existe.

**Critério 2** Não deve prosseguir com login inválido, não cadastrado ou inativo
**Regra** Se o e-mail não estiver cadastrado, o Keycloak exibe a mensagem genérica "Usuário ou senha inválidos.", sem confirmar a existência da conta. Se a conta estiver inativa, exibir "Não foi possível realizar login. Favor, entrar em contato com o setor de Recursos Humanos".

**Critério 3** Não deve prosseguir com senha inválida
**Regra** Se a senha não corresponder ao e-mail informado, exibir a mesma mensagem usada para e-mail não cadastrado ("Usuário ou senha inválidos."), sem indicar qual dos dois está errado.

**Critério 4** Deve realizar login
**Regra** Se a senha corresponder ao e-mail informado, o Keycloak emite o token (Authorization Code com PKCE) e o usuário é direcionado para a página inicial do seu perfil de acesso. O token não é gravado no armazenamento do navegador.

**Critério 5** Tentativas seguidas com senha errada bloqueiam a conta por um tempo.
**Regra** Depois de 5 falhas, o Keycloak impõe uma espera que começa em 60 segundos e cresce até 15 minutos. Não há bloqueio permanente.

**Critério 6** O segundo fator é pedido a quem o configurou.
**Regra** Quem cadastrou um aplicativo autenticador informa o código depois da senha. Quem cadastrou uma chave de acesso (passkey) pode entrar com ela no lugar da senha (HU008).

**Critério 7** O nome de usuário técnico também é aceito.
**Regra** Além do e-mail pessoal, o Keycloak aceita o nome de usuário colaborador-{id}, criado na efetivação (HU017).

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU001-realizar-login.png](../diagramas/sequencia-new/imagens/DS-HU001-realizar-login.png)
