# SIMULAÇÃO CÁLCULO DE FOLHA DE PAGAMENTO - EMPREGADO HORISTA

## 1. Introdução

Cálculo completo da folha de pagamento para empregado horista, considerando jornada mensal apurada por horas trabalhadas, repouso semanal remunerado, eventos variáveis, descontos de frequência, encargos e tributos incidentes.

O cálculo segue a mesma ordem de processamento adotada na simulação do empregado mensalista: apuração da jornada, cálculo dos proventos, cálculo dos reflexos, descontos de frequência, formação das bases de cálculo, INSS, IRRF, FGTS e salário líquido.

## 2. Caso de Validação 02 - Empregado Horista com Horas Extras, Adicional Noturno e Faltas

### Dados de Entrada

| Parâmetro | Valor |
|---|---:|
| Regime de remuneração | Horista |
| Valor da hora normal | R$ 18,0000 |
| Jornada semanal | 44 horas |
| Dias úteis | 25 |
| Dias de descanso | 5 |
| Dependentes para IRRF | 1 |
| Horas extras 50% | 10 horas |
| Horas extras 100% | 4 horas |
| Horas extras outros percentuais | 0 horas |
| Horas noturnas | 12 horas |
| Faltas injustificadas | 1 dia |
| Atrasos | 2 horas |
| Percentual adicional noturno | 20,0000% |
| Percentual FGTS | 8,0000% |

## 3. Jornada de Trabalho

A jornada diária média foi obtida pela divisão da jornada semanal por 6 dias de trabalho:

```
Jornada diária média = 44,0000 / 6,0000 = 7,3333 horas
```

As horas normais previstas no mês foram calculadas pela multiplicação dos dias úteis pela jornada diária média:

```
Horas normais previstas = 25,0000 * 7,3333 = 183,3333 horas
```

A falta injustificada correspondeu a uma jornada diária média:

```
Horas de falta = 1,0000 * 7,3333 = 7,3333 horas
```

As horas normais efetivamente trabalhadas foram:

```
Horas trabalhadas = 183,3333 - 7,3333 (falta) - 2,0000 (atrasos) = 174,0000 horas
```

Base legal: Constituição Federal, art. 7º, XIII; CLT, art. 58.

## 4. Desenvolvimento dos Cálculos

### 4.1 Horas normais previstas

O valor das horas normais previstas foi calculado pela multiplicação da quantidade de horas normais pelo valor da hora:

```
Horas normais = 183,3333 * R$ 18,0000 = R$ 3.300,0000
```

Resultado:

```
R$ 3.300,0000
```

Base legal: CLT, art. 457.

### 4.2 Descanso Semanal Remunerado normal

Para empregado horista, o DSR normal deve ser calculado de forma destacada, pois não está embutido em salário mensal fixo.

Fórmula:

```
DSR normal = (Horas normais previstas / Dias úteis) * Dias de descanso * Valor da hora
```

Memória de cálculo:

```
DSR normal = (183,3333 / 25,0000) * 5,0000 * R$ 18,0000
DSR normal = 36,6667 * R$ 18,0000
DSR normal = R$ 660,0000
```

Resultado:

```
R$ 660,0000
```

Base legal: Lei nº 605/1949.

### 4.3 Horas extras a 50%

As horas extras a 50% foram calculadas aplicando-se o adicional mínimo constitucional:

```
Horas extras 50% = Valor da hora * 1,5000 * Quantidade de horas
Horas extras 50% = R$ 18,0000 * 1,5000 * 10,0000
Horas extras 50% = R$ 270,0000
```

Resultado:

```
R$ 270,0000
```

Base legal: Constituição Federal, art. 7º, XVI; CLT, art. 59.

### 4.4 Horas extras a 100%

As horas extras a 100% foram calculadas com adicional integral:

```
Horas extras 100% = Valor da hora * 2,0000 * Quantidade de horas
Horas extras 100% = R$ 18,0000 * 2,0000 * 4,0000
Horas extras 100% = R$ 144,0000
```

Resultado:

```
R$ 144,0000
```

Base legal: Lei nº 605/1949.

### 4.5 Horas extras em demais percentuais

Não houve horas extras com percentual diferenciado neste cenário:

```
Horas extras demais percentuais = R$ 18,0000 * 1,7500 * 0,0000
Horas extras demais percentuais = R$ 0,0000
```

Resultado:

```
R$ 0,0000
```

Base legal: Constituição Federal, art. 7º, XXVI.

### 4.6 Adicional noturno

O adicional noturno urbano foi calculado com percentual de 20% sobre a hora normal:

```
Adicional noturno = Valor da hora * 20,0000% * Horas noturnas
Adicional noturno = R$ 18,0000 * 0,2000 * 12,0000
Adicional noturno = R$ 43,2000
```

Resultado:

```
R$ 43,2000
```

Base legal: CLT, art. 73.

### 4.7 DSR sobre horas extras

O DSR incidente sobre horas extras foi calculado pela divisão do total das horas extras pelos dias úteis, multiplicada pelos dias de descanso:

```
Total de horas extras = R$ 270,0000 + R$ 144,0000 + R$ 0,0000
Total de horas extras = R$ 414,0000

DSR sobre horas extras = R$ 414,0000 / 25,0000 * 5,0000
DSR sobre horas extras = R$ 82,8000
```

Resultado:

```
R$ 82,8000
```

Base legal: Lei nº 605/1949; Súmula TST nº 172.

### 4.8 DSR sobre adicional noturno

O DSR incidente sobre o adicional noturno foi calculado pela divisão do adicional noturno pelos dias úteis, multiplicada pelos dias de descanso:

```
DSR sobre adicional noturno = R$ 43,2000 / 25,0000 * 5,0000
DSR sobre adicional noturno = R$ 8,6400
```

Resultado:

```
R$ 8,6400
```

Base legal: Lei nº 605/1949; CLT, art. 73.

### 4.9 Desconto por falta injustificada

O desconto da falta injustificada foi calculado pela quantidade de horas da jornada diária média:

```
Falta injustificada = 7,3333 * R$ 18,0000
Falta injustificada = R$ 132,0000
```

Resultado:

```
R$ 132,0000
```

Base legal: Lei nº 605/1949.

### 4.10 Desconto por atrasos

O desconto por atraso foi calculado pela quantidade de horas de atraso:

```
Atrasos = 2,0000 * R$ 18,0000
Atrasos = R$ 36,0000
```

Resultado:

```
R$ 36,0000
```

Base legal: CLT, art. 457.

### 4.11 Perda do Descanso Semanal Remunerado

Considerando a falta injustificada, foi aplicado o desconto de um DSR correspondente à jornada diária média:

```
Perda de DSR = 7,3333 * R$ 18,0000 * 1,0000
Perda de DSR = R$ 132,0000
```

Resultado:

```
R$ 132,0000
```

Base legal: Lei nº 605/1949.

## 5. Formação das Bases de Cálculo

### 5.1 Total de proventos

```
Total de proventos =
R$ 3.300,0000
+ R$ 660,0000
+ R$ 270,0000
+ R$ 144,0000
+ R$ 0,0000
+ R$ 43,2000
+ R$ 82,8000
+ R$ 8,6400
```

```
Total de proventos = R$ 4.508,6400
```

### 5.2 Total de descontos de frequência

```
Descontos de frequência =
R$ 132,0000
+ R$ 36,0000
+ R$ 132,0000
```

```
Descontos de frequência = R$ 300,0000
```

### 5.3 Base de INSS

```
Base INSS = Total de proventos - Descontos de frequência
Base INSS = R$ 4.508,6400 - R$ 300,0000
Base INSS = R$ 4.208,6400
```

### 5.4 Base de FGTS

```
Base FGTS = Total de proventos - Descontos de frequência
Base FGTS = R$ 4.508,6400 - R$ 300,0000
Base FGTS = R$ 4.208,6400
```

## 6. Encargos Apurados

### 6.1 INSS progressivo

O INSS foi calculado de forma progressiva:

| Faixa | Memória | Valor |
|---|---|---:|
| Até R$ 1.621,0000 - 7,5000% | R$ 1.621,0000 * 7,5000% | R$ 121,5750 |
| De R$ 1.621,0100 a R$ 2.902,8400 - 9,0000% | R$ 1.281,8400 * 9,0000% | R$ 115,3656 |
| De R$ 2.902,8500 a R$ 4.354,2700 - 12,0000% | R$ 1.305,8000 * 12,0000% | R$ 156,6960 |
| De R$ 4.354,2800 até R$ 8.475,5500 - 14,0000% | R$ 0,0000 * 14,0000% | R$ 0,0000 |

```
Total INSS = R$ 121,5750 + R$ 115,3656 + R$ 156,6960 + R$ 0,0000
Total INSS = R$ 393,6366
```

Resultado:

```
INSS = R$ 393,6366
```

Base legal: Lei nº 8.212/1991; Emenda Constitucional nº 103/2019.

### 6.2 IRRF

#### Base legal

```
Base IRRF legal = Base INSS - INSS - Dedução por dependente
Base IRRF legal = R$ 4.208,6400 - R$ 393,6366 - R$ 189,5900
Base IRRF legal = R$ 3.625,4134
```

#### Base simplificada

```
Base IRRF simplificada = Base INSS - Desconto simplificado
Base IRRF simplificada = R$ 4.208,6400 - R$ 607,2000
Base IRRF simplificada = R$ 3.601,4400
```

Como a base simplificada apresentou menor valor tributável, ela foi utilizada para o cálculo do imposto.

```
IRRF = R$ 3.601,4400 * 15,0000% - R$ 394,1600
IRRF = R$ 540,2160 - R$ 394,1600
IRRF = R$ 146,0560
```

Resultado:

```
IRRF = R$ 146,0560
```

Base legal: Decreto nº 9.580/2018.

### 6.3 FGTS

O FGTS corresponde a encargo patronal e não é descontado do empregado:

```
FGTS = Base FGTS * 8,0000%
FGTS = R$ 4.208,6400 * 0,0800
FGTS = R$ 336,6912
```

Resultado:

```
FGTS = R$ 336,6912
```

Base legal: Lei nº 8.036/1990.

## 7. Resultado Final

| Descrição | Valor |
|---|---:|
| Horas normais | R$ 3.300,0000 |
| DSR normal | R$ 660,0000 |
| Horas extras 50% | R$ 270,0000 |
| Horas extras 100% | R$ 144,0000 |
| Horas extras outros percentuais | R$ 0,0000 |
| Adicional noturno | R$ 43,2000 |
| DSR sobre horas extras | R$ 82,8000 |
| DSR sobre adicional noturno | R$ 8,6400 |
| **Total de proventos** | **R$ 4.508,6400** |
| Falta injustificada | R$ 132,0000 |
| Atrasos | R$ 36,0000 |
| Perda de DSR | R$ 132,0000 |
| INSS | R$ 393,6366 |
| IRRF | R$ 146,0560 |
| Outros descontos | R$ 0,0000 |
| **Total de descontos** | **R$ 839,6926** |
| **Salário líquido** | **R$ 3.668,9474** |

## 8. Bases Informativas

| Base / Encargo | Valor |
|---|---:|
| Base de cálculo do INSS | R$ 4.208,6400 |
| Base de cálculo do FGTS | R$ 4.208,6400 |
| FGTS do mês | R$ 336,6912 |
| Base IRRF legal | R$ 3.625,4134 |
| Base IRRF simplificada | R$ 3.601,4400 |
| Base IRRF utilizada | R$ 3.601,4400 |

Conferência:

```
Salário líquido = Total de proventos - Total de descontos
Salário líquido = R$ 4.508,6400 - R$ 839,6926
Salário líquido = R$ 3.668,9474
```
