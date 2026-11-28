# HU011 – Pesquisar Funcionário

**Requisito:** RF010

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Pesquisar colaboradores ativos
**PARA** Abrir cadastro e fazer alterações necessárias

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Pesquisar
**Regra** A busca aceita trechos do nome, do e-mail ou da matrícula. O frontend chama a lista de colaboradores ativos com o termo digitado. Sem termo, lista todos os ativos.

**Critério 2** Informar ausência
**Regra** Caso a busca não encontre nenhum colaborador, é mostrada a mensagem "Nenhum colaborador ativo foi encontrado."

**Critério 3** Mascarar CPF
**Regra** Backend retorna CPF mascarado na lista; completo apenas no cadastro.

**Critério 4** Restringir acesso
**Regra** Somente RH; demais recebem 403.
