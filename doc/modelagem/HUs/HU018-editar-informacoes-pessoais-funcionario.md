# HU018 – Editar Informações Pessoais Funcionário

**Requisito:** RF010

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Corrigir os dados pessoais de um colaborador ativo e revisar as mudanças
**PARA** Manter seu cadastro atualizado com registro do estado anterior

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Só colaboradores ativos podem ser alterados.
**Regra** O Funcionário de RH ou Gestor de RH seleciona um colaborador ativo (HU011). CPF e data de nascimento não são editáveis nessa operação; o backend não oferece sua alteração nessa requisição.

**Critério 2** O usuário deve revisar o que efetivamente mudou.
**Regra** Ao solicitar a confirmação, o sistema apresenta apenas os campos alterados, no formato antes e depois. Sem diferenças, informa que não há alterações pendentes. É possível retornar à edição sem perder o preenchimento.

**Critério 3** A confirmação persiste as alterações validadas.
**Regra** PUT /api/colaboradores/{id}/dados-pessoais valida os dados. Alterações no nome ou no e-mail pessoal são propagadas à identidade do colaborador no Keycloak; o backend tenta compensar a mudança externa se a transação local falhar.

**Critério 4** O histórico cadastral conserva a comparação anterior e nova.
**Regra** O sistema registra, antes e depois, os campos que mudaram em HistoricoCadastralColaborador, com data/hora e identificador do autor. A seção de histórico é obtida por GET /api/colaboradores/{id}/historico/cadastral.

**Critério 5** A auditoria registra a operação sem duplicar os dados pessoais.
**Regra** O evento de auditoria registra ator, ação, entidade afetada e momento. Os valores anteriores e novos ficam no histórico cadastral, não nos campos do evento de auditoria (HU025/HU026).

**Critério 6** Não é permitido acesso fora dos perfis de RH.
**Regra** A API de edição exige FUNCIONARIO_RH ou GESTOR_RH. Erros de validação ou indisponibilidade da atualização de identidade não devem resultar em confirmação de uma alteração que não foi persistida.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU018-editar-informacoes-pessoais-funcionario.png](../diagramas/sequencia-new/imagens/DS-HU018-editar-informacoes-pessoais-funcionario.png)
