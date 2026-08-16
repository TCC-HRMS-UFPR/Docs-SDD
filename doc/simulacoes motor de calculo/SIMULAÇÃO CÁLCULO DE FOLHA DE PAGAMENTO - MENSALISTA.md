# SIMULAÇÃO CÁLCULO DE FOLHA DE PAGAMENTO - EMPREGADO MENSALISTA

## 1. Introdução

Cálculo completo da folha de pagamento para empregado mensalista, considerando salário mensal fixo, jornada contratual mensal, horas extras, descanso semanal remunerado sobre variáveis, descontos de frequência, encargos incidentes, INSS, IRRF, FGTS e salário líquido.

O cálculo segue a ordem de processamento adotada nas demais simulações: apuração da jornada, cálculo dos proventos, cálculo dos reflexos, descontos de frequência, formação das bases de cálculo, INSS, IRRF, FGTS e salário líquido.

Para empregado mensalista, o salário mensal já remunera os dias úteis e os descansos normais do mês. Por isso, o DSR normal não é calculado em rubrica destacada, diferentemente do empregado horista.

## 2. Caso de Validação 01 - Empregado Mensalista com Horas Extras e Falta

### Dados de Entrada

| Parâmetro | Valor |
|---|---:|
| Regime de remuneração | Mensalista |
| Salário base | R$ 3.500,0000 |
| Jornada mensal | 220 horas |
| Dias úteis | 25 |
| Dias de descanso | 5 |
| Dependentes para IRRF | 2 |
| Horas extras 50% | 12 horas |
| Faltas injustificadas | 1 dia |
| Semanas afetadas por falta | 1 |
| Percentual FGTS | 8,0000% |
| Dedução por dependente usada na simulação | R$ 189,5900 |
| Desconto simplificado mensal usado na simulação | R$ 607,2000 |

### Parâmetros de Tabelas Utilizados

Os valores abaixo são parâmetros do cenário de validação e devem ser conferidos nas fontes oficiais vigentes antes de uso em folha real.

| Parâmetro | Valor |
|---|---:|
| Salário mínimo nacional usado na simulação | R$ 1.621,0000 |
| Faixa INSS 1 | Até R$ 1.621,0000 - 7,5000% |
| Faixa INSS 2 | De R$ 1.621,0100 a R$ 2.902,8400 - 9,0000% |
| Faixa INSS 3 | De R$ 2.902,8500 a R$ 4.354,2700 - 12,0000% |
| Faixa INSS 4 | De R$ 4.354,2800 a R$ 8.475,5500 - 14,0000% |
| Faixa IRRF aplicada no cenário | 15,0000% |
| Parcela a deduzir do IRRF aplicada no cenário | R$ 394,1600 |

Critério aplicado:

```
Os cálculos abaixo utilizam valores sem arredondamento prematuro.
O arredondamento para centavos ocorre no fechamento da rubrica.
```

## 3. Jornada de Trabalho

O valor da hora normal foi obtido pela divisão do salário mensal pela jornada mensal contratada:

```
Valor da hora normal = Salário base / Jornada mensal
Valor da hora normal = R$ 3.500,0000 / 220,0000
Valor da hora normal = R$ 15,9091
```

Base legal: CLT, art. 64.

## 4. Desenvolvimento dos Cálculos

### 4.1 Salário base

Para empregado mensalista, o salário base mensal é lançado integralmente quando não há proporcionalidade por admissão, desligamento ou afastamento no período.

```
Salário base = R$ 3.500,0000
```

Resultado:

```
R$ 3.500,0000
```

Base legal: CLT, art. 457.

### 4.2 Horas extras a 50%

As horas extras a 50% foram calculadas aplicando-se o adicional mínimo constitucional:

```
Horas extras 50% = Valor da hora * 1,5000 * Quantidade de horas
Horas extras 50% = R$ 15,909090... * 1,5000 * 12,0000
Horas extras 50% = R$ 286,3636
```

Resultado:

```
R$ 286,3636
```

Base legal: Constituição Federal, art. 7º, XVI; CLT, art. 59.

### 4.3 DSR sobre horas extras

O DSR incidente sobre horas extras foi calculado pela divisão do total de horas extras pelos dias úteis, multiplicada pelos dias de descanso:

```
DSR sobre horas extras = Total de horas extras / Dias úteis * Dias de descanso
DSR sobre horas extras = R$ 286,3636 / 25,0000 * 5,0000
DSR sobre horas extras = R$ 57,2727
```

Resultado:

```
R$ 57,2727
```

Base legal: Lei nº 605/1949; Súmula TST nº 172.

### 4.4 Desconto por falta injustificada

O desconto da falta injustificada foi calculado pela divisão do salário mensal por 30 dias:

```
Falta injustificada = Salário mensal / 30 * Dias de falta
Falta injustificada = R$ 3.500,0000 / 30,0000 * 1,0000
Falta injustificada = R$ 116,6667
```

Resultado:

```
R$ 116,6667
```

Base legal: CLT, art. 457; Lei nº 605/1949.

### 4.5 Perda do Descanso Semanal Remunerado

Considerando uma falta injustificada em uma semana afetada, foi aplicado o desconto de um DSR:

```
Perda de DSR = Salário mensal / 30 * Semanas afetadas
Perda de DSR = R$ 3.500,0000 / 30,0000 * 1,0000
Perda de DSR = R$ 116,6667
```

Resultado:

```
R$ 116,6667
```

Base legal: Lei nº 605/1949.

## 5. Formação das Bases de Cálculo

### 5.1 Total de proventos

```
Total de proventos =
R$ 3.500,0000
+ R$ 286,3636
+ R$ 57,2727
```

```
Total de proventos = R$ 3.843,6364
```

### 5.2 Total de descontos de frequência

```
Descontos de frequência =
R$ 116,6667
+ R$ 116,6667
```

```
Descontos de frequência = R$ 233,3333
```

### 5.3 Base de INSS

```
Base INSS = Total de proventos - Descontos de frequência
Base INSS = R$ 3.843,6364 - R$ 233,3333
Base INSS = R$ 3.610,3030
```

### 5.4 Base de FGTS

```
Base FGTS = Total de proventos - Descontos de frequência
Base FGTS = R$ 3.843,6364 - R$ 233,3333
Base FGTS = R$ 3.610,3030
```

## 6. Encargos Apurados

### 6.1 INSS progressivo

O INSS foi calculado de forma progressiva, sem arredondamento por faixa:

| Faixa | Memória | Valor |
|---|---|---:|
| Até R$ 1.621,0000 - 7,5000% | R$ 1.621,0000 * 7,5000% | R$ 121,5750 |
| De R$ 1.621,0100 a R$ 2.902,8400 - 9,0000% | R$ 1.281,8400 * 9,0000% | R$ 115,3656 |
| De R$ 2.902,8500 a R$ 4.354,2700 - 12,0000% | R$ 707,4630 * 12,0000% | R$ 84,8956 |
| De R$ 4.354,2800 até R$ 8.475,5500 - 14,0000% | R$ 0,0000 * 14,0000% | R$ 0,0000 |

```
Total INSS = R$ 121,5750 + R$ 115,3656 + R$ 84,8956 + R$ 0,0000
Total INSS = R$ 321,8362
```

Resultado:

```
INSS = R$ 321,8362
```

Base legal: Lei nº 8.212/1991; Emenda Constitucional nº 103/2019.

### 6.2 IRRF

#### Base legal

```
Dedução por dependentes = R$ 189,5900 * 2,0000
Dedução por dependentes = R$ 379,1800

Base IRRF legal = Base INSS - INSS - Dedução por dependentes
Base IRRF legal = R$ 3.610,3030 - R$ 321,8362 - R$ 379,1800
Base IRRF legal = R$ 2.909,2869
```

#### Base simplificada

```
Base IRRF simplificada = Base INSS - Desconto simplificado
Base IRRF simplificada = R$ 3.610,3030 - R$ 607,2000
Base IRRF simplificada = R$ 3.003,1030
```

Como a base legal apresentou menor valor tributável, ela foi utilizada para o cálculo do imposto.

```
IRRF = Base IRRF utilizada * Alíquota - Parcela a deduzir
IRRF = R$ 2.909,2869 * 15,0000% - R$ 394,1600
IRRF = R$ 436,3930 - R$ 394,1600
IRRF = R$ 42,2330
```

Resultado:

```
IRRF = R$ 42,2330
```

Base legal: Decreto nº 9.580/2018; atos vigentes da Receita Federal.

### 6.3 FGTS

O FGTS corresponde a encargo patronal e não é descontado do empregado:

```
FGTS = Base FGTS * 8,0000%
FGTS = R$ 3.610,3030 * 0,0800
FGTS = R$ 288,8242
```

Resultado:

```
FGTS = R$ 288,8242
```

Base legal: Lei nº 8.036/1990, art. 15.

## 7. Resultado Final

| Descrição | Valor |
|---|---:|
| Salário base | R$ 3.500,0000 |
| Horas extras 50% | R$ 286,3636 |
| DSR sobre horas extras | R$ 57,2727 |
| **Total de proventos** | **R$ 3.843,6364** |
| Falta injustificada | R$ 116,6667 |
| Perda de DSR | R$ 116,6667 |
| INSS | R$ 321,8362 |
| IRRF | R$ 42,2330 |
| Outros descontos | R$ 0,0000 |
| **Total de descontos** | **R$ 597,4025** |
| **Salário líquido** | **R$ 3.246,2338** |

Resultado arredondado em centavos:

| Descrição | Valor |
|---|---:|
| Total de proventos | R$ 3.843,64 |
| Descontos de frequência | R$ 233,34 |
| INSS | R$ 321,84 |
| IRRF | R$ 42,23 |
| Salário líquido | R$ 3.246,23 |

## 8. Bases Informativas

| Base / Encargo | Valor |
|---|---:|
| Base de cálculo do INSS | R$ 3.610,3030 |
| Base de cálculo do FGTS | R$ 3.610,3030 |
| FGTS do mês | R$ 288,8242 |
| Base IRRF legal | R$ 2.909,2869 |
| Base IRRF simplificada | R$ 3.003,1030 |
| Base IRRF utilizada | R$ 2.909,2869 |

Conferência:

```
Salário líquido = Total de proventos - Total de descontos
Salário líquido = R$ 3.843,6364 - R$ 597,4025
Salário líquido = R$ 3.246,2338
```

## 9. Observações de Validação

O cálculo final adota o critério de não arredondar valores intermediários. Com isso:

- Horas extras resultam em R$ 286,3636 antes do arredondamento final.
- DSR sobre horas extras resulta em R$ 57,2727 antes do arredondamento final.
- INSS progressivo resulta em R$ 321,8362 antes do arredondamento final.
- O salário líquido arredondado em centavos resulta em R$ 3.246,23.
- O FGTS do mês é informativo e não compõe os descontos do empregado.

## 10. Fontes oficiais de referência

- CLT: https://www.planalto.gov.br/ccivil_03/decreto-lei/del5452.htm
- Constituição Federal: https://www.planalto.gov.br/ccivil_03/constituicao/constituicao.htm
- Lei nº 605/1949: https://www.planalto.gov.br/ccivil_03/leis/l0605.htm
- Lei nº 8.212/1991: https://www.planalto.gov.br/ccivil_03/leis/l8212cons.htm
- Lei nº 8.036/1990: https://www.planalto.gov.br/ccivil_03/leis/l8036consol.htm
- Decreto nº 9.580/2018: https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/decreto/d9580.htm
- eSocial, documentação técnica: https://www.gov.br/esocial/pt-br/documentacao-tecnica
- FGTS Digital: https://www.gov.br/trabalho-e-emprego/pt-br/servicos/empregador/fgtsdigital
- TST, súmulas: https://www.tst.jus.br/sumulas
