# HU046 – Consultar Assistente de RH

**Requisito:** RF014

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Fazer perguntas sobre a folha e solicitar sugestões de expressões do motor
**PARA** Obter apoio operacional sem alterar automaticamente o cadastro ou os cálculos

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Apenas os perfis de RH podem utilizar o assistente.
**Regra** O botão aparece para Funcionário de RH e Gestor de RH. O endpoint POST /api/assistente/mensagens exige FUNCIONARIO_RH ou GESTOR_RH; requisições sem autorização são recusadas.

**Critério 2** A solicitação pode usar contexto funcional limitado.
**Regra** O frontend envia a mensagem, o contrato e a variável selecionados e um histórico recente limitado. O backend monta o catálogo de variáveis da configuração ativa do motor. Com um contrato selecionado, os valores contratuais dele, inclusive o salário, vão ao provedor, sem o identificador do contrato. Mensagens com CPF, e-mail ou telefone são recusadas (400).

**Critério 3** A entrada e o histórico respeitam os limites da API.
**Regra** A mensagem tem até 4.000 caracteres. O frontend envia apenas as últimas 12 mensagens anteriores e limita a requisição JSON a 64 KiB. A API valida a estrutura e responde 413 acima de 64 KiB. Cada usuário pode fazer 10 consultas por minuto, uma de cada vez (429), e a resposta do provedor tem até 30 segundos (504).

**Critério 4** Uma expressão sugerida é validada antes de aparecer como utilizável.
**Regra** A resposta estruturada do provedor é examinada pelo backend. Sugestões de fórmula passam pelas validações do motor (GrafoCalculo), incluindo sintaxe, referências e ciclos. Quando o motor recusa a sugestão, a expressão não aparece, e a tela informa "O assistente sugeriu uma expressão que o motor recusou. Reformule o pedido ou escreva a expressão no editor."

**Critério 5** O assistente não grava alterações na folha.
**Regra** Respostas e sugestões são informativas. Copiar uma expressão não a cadastra automaticamente; qualquer inclusão ou edição depende das ações das histórias HU028 e HU029 e das respectivas permissões.

**Critério 6** Disponibilidade e limitações são comunicadas.
**Regra** Quando o assistente está desabilitado no ambiente, a API responde 503. Falhas de provedor, timeout, limitação de consultas ou recusa de conteúdo são apresentadas ao usuário sem confirmar alterações. A interface permite limpar o histórico local da conversa.

**Critério 7** O apoio não substitui validação trabalhista.
**Regra** A validação do motor confere sintaxe, referências e ciclos, mas não a conformidade com a legislação, a convenção coletiva ou as tabelas tributárias vigentes. A revisão das regras permanece responsabilidade do Gestor de RH.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU046-consultar-assistente-de-rh.png](../diagramas/sequencia-new/imagens/DS-HU046-consultar-assistente-de-rh.png)
