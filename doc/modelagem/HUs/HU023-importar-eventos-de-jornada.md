# HU023 – Importar Eventos de Jornada

**Requisito:** RF011, RF013

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Enviar CSV de eventos do mês por contrato
**PARA** Calcular folha da competência

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Validar estrutura
**Regra** Uma linha para cada matrícula ativa, todas presentes, com a coluna matricula em primeiro lugar e uma coluna por entrada ativa, sem colunas repetidas; separador ; ou vírgula, decimais com ponto ou vírgula até duas casas, BOM e aspas aceitos; GET .../variaveis.

**Critério 2** Validar erros antes da API
**Regra** Coluna desconhecida ou não entrada, obrigatória ausente ou vazia, matrícula repetida, negativo, mais de duas casas, quantidade de colunas divergente.

**Critério 3** Enviar
**Regra** Opcionais vazias ou zero omitidas; obrigatórias sempre enviadas inclusive zero; POST .../uploads em JSON. Se o servidor recusar o conteúdo, o envio é gravado como Falhou e aparece no histórico.

**Critério 4** Acompanhar
**Regra** GET .../uploads/{id} a cada dois segundos até Calculado ou Falhou; atualizar competência e histórico (HU022).

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU023-importar-eventos-de-jornada.png](../diagramas/sequencia-new/imagens/DS-HU023-importar-eventos-de-jornada.png)
