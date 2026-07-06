# Modelagem Inicial do Módulo de Folha de Pagamento

## Objetivo
Fazer a documentação da modelagem inicial do módulo de folha de pagamento, focando nas classes/responsabilidades/relacionamentos necessários para apoiar a construção do diagrama de classes da sprint.

## Requisitos relacionados
- RF022 – Importação de eventos de jornada
- RF024 – Cadastro de contratos com vinculação de rubricas
- RF025 – Processamento de folha mensal
- RF026 – Cadastro e configuração de rubricas
- RF029 – Fechar folha de pagamento
- RF030 – Reabrir folha de pagamento
- RNF002 – Segurança e Privacidade
- RNF004 – Auditabilidade de Registros

## Cenários considerados
A modelagem considera os cenários de cálculo de folha para:
- funcionário mensalista
- funcionário horista
- funcionário aprendiz

-Integrações com férias, rescisão, rubricas, contratos, eventos de jornada, holerites e fechamento de competência.

## Fluxo geral do processamento da folha
1. Selecionar ou abrir uma competência mensal.
2. Buscar funcionários com contratos ativos na competência.
3. Importar ou consultar eventos de jornada do período.
4. Identificar rubricas fixas vinculadas ao contrato.
5. Identificar rubricas variáveis lançadas na competência.
6. Calcular proventos.
7. Calcular descontos.
8. Compor bases de INSS, FGTS e IRRF.
9. Aplicar alíquotas e regras de incidência.
10. Apurar salário líquido.
11. Gerar memória de cálculo.
12. Gerar holerite.
13. Fechar competência.
14. Publicar holerites no portal do funcionário.
15. Registrar logs de auditoria em operações críticas.

## Classes principais sugeridas/Simulacoes

### Competencia
Representação do período de apuração da folha, identificando por mês e ano.

Atributos Simulação:
- id
- mes
- ano
- status
- dataAbertura
- dataFechamento

Métodos Simulação:
- abrir()
- fechar()
- reabrir()

### FolhaPagamento
Processamento da folha de pagamento de uma empresa em determinada competência.

Atributos Simulação:
- id
- competencia
- empresa
- status
- dataProcessamento
- totalProventos
- totalDescontos
- totalLiquido

Métodos:
- processar()
- recalcular()
- fechar()
- reabrir()
- gerarHolerites()

### ItemFolha
Representa cada verba calculada na folha de um funcionário.

Atributos:
- id
- folhaPagamento
- funcionario
- contratoTrabalho
- rubrica
- referencia
- quantidade
- valor
- tipo
- baseINSS
- baseFGTS
- baseIRRF

Métodos:
- calcularValor()
- calcularIncidencias()

### Rubrica
Representa uma verba de provento ou desconto utilizada no cálculo da folha.

Atributos:
- id
- codigo
- descricao
- tipo
- natureza
- incideINSS
- incideFGTS
- incideIRRF
- formulaCalculo
- ativa

Métodos:
- validarFormula()
- verificarIncidencia()

### ContratoRubrica
Representa a vinculação de rubricas fixas ou recorrentes ao contrato de trabalho.

Atributos:
- id
- contratoTrabalho
- rubrica
- valor
- percentual
- dataInicio
- dataFim
- ativa

### EventoJornada
Representa eventos importados ou registrados para compor o cálculo da folha.

Atributos:
- id
- funcionario
- competencia
- tipoEvento
- quantidade
- dataReferencia
- origem

Exemplos de eventos:
- horas extras
- faltas
- atrasos
- adicional noturno
- DSR

### Holerite
Representa o demonstrativo de pagamento gerado para o funcionário.

Atributos:
- id
- funcionario
- competencia
- folhaPagamento
- dataGeracao
- valorBruto
- valorDescontos
- valorLiquido
- arquivoPdf

Métodos:
- gerarPDF()
- disponibilizar()

### MemoriaCalculo
Registra a composição detalhada do cálculo realizado.

Atributos:
- id
- folhaPagamento
- funcionario
- descricao
- baseCalculo
- aliquota
- valorCalculado
- dataRegistro

### TabelaINSS
Representa as faixas e alíquotas utilizadas para cálculo de INSS.

Atributos:
- id
- ano
- faixaInicial
- faixaFinal
- aliquota
- parcelaDeduzir

### TabelaIRRF
Representa as faixas e alíquotas utilizadas para cálculo de IRRF.

Atributos:
- id
- ano
- faixaInicial
- faixaFinal
- aliquota
- parcelaDeduzir

### ParametroFGTS
Representa o percentual ou regra utilizada para cálculo do FGTS.

Atributos:
- id
- tipoContrato
- percentual
- vigenciaInicio
- vigenciaFim

### HistoricoProcessamentoFolha
Representa o histórico de execuções, reprocessamentos, fechamento e reabertura da folha.

Atributo:
- id
- folhaPagamento
- competencia
- usuarioResponsavel
- acao
- dataHora
- observacao

## Relacionamentos principais
- Empresa 1..* Funcionario
- Funcionario 1..* ContratoTrabalho
- ContratoTrabalho 1..* ContratoRubrica
- Rubrica 1..* ContratoRubrica
- Competencia 1..* FolhaPagamento
- FolhaPagamento 1..* ItemFolha
- ItemFolha *..1 Rubrica
- Funcionario 1..* EventoJornada
- Competencia 1..* EventoJornada
- FolhaPagamento 1..* Holerite
- Funcionario 1..* Holerite
- Competencia 1..* Holerite
- FolhaPagamento 1..* MemoriaCalculo
- FolhaPagamento 1..* HistoricoProcessamentoFolha

## Integrações com outros módulos

### Integração com colaboradores e contratos
O módulo de folha depende dos dados de funcionário, contrato de trabalho, cargo, jornada, departamento e empresa. Essas informações definem salário-base, modalidade de pagamento, jornada mensal, rubricas fixas e situação contratual.

### Integração com férias
Valores de férias calculados e quitados podem impactar a competência mensal, especialmente em relação a descontos, adiantamentos, recibos e demonstrativos.

### Integração com rescisão
A rescisão pode gerar verbas proporcionais e alterar o status do contrato de trabalho. Dependendo da competência, os valores rescisórios devem ser considerados na folha ou em demonstrativo específico.

### Integração com auditoria
Operações como fechamento, reabertura, reprocessamento e alteração de rubricas devem gerar registros de auditoria, identificando usuário, data, ação e justificativa.

## Observações para o diagrama de classes
A classe FolhaPagamento deve centralizar o processamento da competência mensal. A classe ItemFolha deve representar cada verba calculada para um funcionário. A classe Rubrica deve armazenar as regras de incidência e parametrização de proventos e descontos. A classe EventoJornada deve alimentar o cálculo com informações variáveis do período. O fechamento e a reabertura da folha devem gerar histórico e logs de auditoria.
