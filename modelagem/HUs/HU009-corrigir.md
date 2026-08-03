# HU009 – Visualizar Solicitações Férias [Confirmar rubricas para recibo de férias]

**SENDO** Funcionário
**QUERO** Visualizar meu histórico de solicitações de férias
**PARA** Consultar as solicitações em processo de aprovação, rejeitadas e aprovadas (períodos de descanso passados) e emitir a segunda via dos meus recibos de férias

**TELA:**

**Componentes:**
- Sub-Nav Bar (Menu interno de Férias):
  - Calendário (Direciona para "Visualizar Calendário Férias")
  - Solicitar Férias (Direciona para "Solicitar Férias Período Aquisitivo")
  - Solicitações de férias (Aba ativa / Página atual)
- Drop-down com opções para filtragem de solicitações por tipo ("Quitadas" [Default], "Em andamento", "Rejeitadas")


- Tabela / Listagem de Solicitações de Férias:
  - Cada linha da listagem representa uma solicitação de férias:
    - Período Aquisitivo de referência (Ex: 01/03/2024 a 28/02/2025)
    - Período de Gozo (Ex: 05/05/2025 a 24/05/2025)
    - Dias de Gozo (Ex: 20 dias)
    - Dias de Abono Pecuniário (Ex: 10 dias, ou exibir "-" se não houver)
    - Se for da listagem de solicitações "Quitadas", inclui botão "Visualizar Recibo"
    - Se for da listagem de solicitações "Em andamento", inclui tag com status da solicitação de férias
    - Se for da listagem de solicitações "Rejeitadas", inclui tag com status da solicitação de férias rejeitada e botão "Visualizar Justificativa Rejeição"

- Modal "Recibo de Férias"
  - Nome da empresa
  - CNPJ da empresa
  - Nome do empregado
  - CPF do empregado
  - Período Aquisitivo
    - Data de início
    - Data de fim
  - Período de gozo de férias
    - Data de início
    - Data de fim
  - Lista de vencimentos (em cor verde)
    - Nome, Referência e Valor referentes ao salário devido às Férias
    - Nome, Referência e Valor referentes a um terço do salário, a ser recebido em adição ao valor devido
    - Mais rubricas de vencimentos (Nome, Referência e Valor)
  - Lista de descontos (em cor vermelha)
    - Nome, Referência e Valor referentes ao INSS
  - Botão "Baixar Recibo" (ícone de download que baixa o recibo em PDF)

- Modal "Justificativa Rejeição"
  - Tag com status da solicitação de férias rejeitada ("Rejeitada pelo Gestor" ou "Rejeitada pelo RH")
  - Justificativa inserida por quem rejeitou a solicitação

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** O sistema deve buscar na API a listagem de solicitações de férias quitadas referentes ao funcionário, contendo pré-selecionado no drop-down a listagem "Quitadas", na primeira exibição da tela
**Regra** Os registros devem ser exibidos em ordem cronológica decrescente, em relação ao período de gozo (solicitações com período de gozo mais recente aparecem no topo da lista)

**Critério 2** Quando o usuário selecionar a opção "Em andamento" no drop-down de tipo de solicitações, o sistema deve buscar na API a listagem de solicitações de férias em andamento (ainda não quitadas e ainda não rejeitadas) referentes ao funcionário
**Regra** Os registros devem ser exibidos em ordem cronológica decrescente, em relação ao período de gozo (solicitações com período de gozo mais recente aparecem no topo da lista)

**Critério 3** Quando o usuário selecionar a opção "Rejeitadas" no drop-down de tipo de solicitações, o sistema deve buscar na API a listagem de solicitações de férias rejeitadas referentes ao funcionário
**Regra** Os registros devem ser exibidos em ordem cronológica decrescente, em relação ao período de gozo (solicitações com período de gozo mais recente aparecem no topo da lista)

**Critério 4** Quando o usuário selecionar a opção "Quitadas" no drop-down de tipo de solicitações, o sistema deve buscar na API a listagem de solicitações de férias quitadas referentes ao funcionário
**Regra** Os registros devem ser exibidos em ordem cronológica decrescente, em relação ao período de gozo (solicitações com período de gozo mais recente aparecem no topo da lista)

**Critério 5** Tratar o estado de tela caso o funcionário seja novo ou nunca tenha solicitado férias na empresa.
**Regra** Se a API retornar uma lista vazia, o sistema deve exibir centralizado na tela o texto informativo: "Você ainda não possui solicitações de férias [tipo de solicitação selecionado no Drop-down]".

**Critério 6** Quando, na listagem de solicitações quitadas, o usuário clicar no botão "Visualizar Recibo" de uma solicitação quitada, deve ser aberto o modal "Recibo de Férias" com as informações referentes à solicitaçao quitada clicada já carregadas

**Critério 7** O modal "Visualizar Recibo" deve permitir ao funcionário exportar o documento gerado pelo RH de forma individual, ao clicar no botão "Baixar Recibo"
**Regra** Ao clicar no botão "Baixar Recibo", o frontend deve realizar a chamada para a rota de download da API, gerando o arquivo correspondente e iniciando o download automático do Recibo de Férias em formado PDF.

**Critério 8** Quando, na listagem de solicitações rejeitadas, o usuário clicar no botão "Visualizar Justificativa Rejeição" de uma solicitação rejeitada, deve ser aberto o modal "Visualizar Justificativa Rejeição" com as informações referente à solicitação rejeitada já carregadas