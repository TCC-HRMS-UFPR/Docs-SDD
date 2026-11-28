# HU007 – Visualizar Perfil Colaborador

**Requisito:** RF006

**SENDO** Funcionário
**QUERO** Abrir o perfil de um colaborador a partir do organograma
**PARA** Saber o cargo, a área e a unidade em que ele trabalha

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** O modal abre ao clicar em qualquer pessoa do organograma.
**Regra** O clique no nome do colaborador ou do gestor da área busca GET /api/organograma/colaboradores/{id} e mostra os dados no modal, com o fundo escurecido. Enquanto carrega, aparece um indicador de progresso; em caso de erro, a mensagem fica no próprio modal.

**Critério 2** O perfil só tem dados institucionais.
**Regra** A resposta é um DTO próprio do organograma, com nome, cargo, departamento, centro de custo, estabelecimento, empresa e foto, sem CPF, endereço, contatos, salário, dependentes ou dados bancários. A foto é carregada com o token e não fica gravada no navegador.

**Critério 3** O modal fecha sem perder a navegação.
**Regra** Fecha pelo botão "Fechar", pelo "X" ou com clique fora do modal; o foco volta ao elemento que o abriu.

**Critério 4** Todos os perfis funcionais podem consultar.
**Regra** /api/organograma aceita FUNCIONARIO, GESTOR, FUNCIONARIO_RH e GESTOR_RH; o ADMIN técnico não tem acesso.
