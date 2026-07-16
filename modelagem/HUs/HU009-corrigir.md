# HU009 – Visualizar Solicitações Férias [Corrigir]

**SENDO** Funcionário
**QUERO** Visualizar meu histórico de férias quitadas
**PARA** Consultar os períodos de descanso passados e emitir a segunda via dos meus recibos de férias

**TELA:**

**Componentes:**
- Sub-Nav Bar (Menu interno de Férias):
  - Calendário (Direciona para "Visualizar Calendário Férias")
  - Solicitar Férias (Direciona para "Solicitar Férias Período Aquisitivo")
  - Férias quitadas (Aba ativa / Página atual)
- Tabela / Listagem de Histórico de Férias:
  - Cada linha da listagem representa um período de férias já pago e processado, contendo:
    - Período Aquisitivo de referência (Ex: 01/03/2024 a 28/02/2025)
    - Período de Gozo (Ex: 05/05/2025 a 24/05/2025)
    - Dias de Gozo (Ex: 20 dias)
    - Dias de Abono Pecuniário (Ex: 10 dias, ou exibir "-" se não houver)
    - Ação: Botão "Baixar Recibo" (Ícone de PDF ou download)

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** O sistema deve buscar na API o histórico de todas as férias do funcionário que já foram calculadas e fechadas pelo RH.
**Regra** Os registros devem ser exibidos em ordem cronológica decrescente (as férias gozadas mais recentemente aparecem no topo da lista).

**Critério 2** Tratar o estado de tela caso o funcionário seja novo ou nunca tenha tirado férias na empresa.
**Regra** Se a API retornar uma lista vazia, o sistema deve exibir centralizado na tela o texto informativo: "Você ainda não possui histórico de férias quitadas".

**Critério 3** Permitir ao funcionário exportar o documento gerado pelo RH de forma individual
**Regra** Ao clicar no botão "Baixar Recibo", o frontend deve realizar a chamada para a rota de download da API, obtendo o arquivo correspondente e iniciado o download automático do Recibo de Férias em formado PDF.
