# HU027 – Pesquisar Variáveis do Motor de Cálculo

**Requisito:** RF015

**SENDO** Gestor de RH
**QUERO** Ver variáveis e fórmulas
**PARA** Entender como cada valor é calculado

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Listar ativas
**Regra** GET /api/fluxos-calculo/FOLHA_PAGAMENTO/variaveis, por tipo e ordem alfabética; excluídas permanecem em folhas antigas.

**Critério 2** Identificar rubrica
**Regra** Variável marcada como provento, desconto ou informativo; sem cadastro separado.

**Critério 3** Autorizar
**Regra** Rota Gestor RH, escrita 403 aos demais.
