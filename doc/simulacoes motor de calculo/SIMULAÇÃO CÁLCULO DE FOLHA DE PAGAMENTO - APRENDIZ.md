# SIMULAÇÃO CÁLCULO DE FOLHA DE PAGAMENTO - EMPREGADO APRENDIZ

## 1. Introdução

Cálculo completo da folha de pagamento para empregado aprendiz, considerando contrato de aprendizagem, jornada reduzida, salário mínimo-hora, descontos de frequência, encargos incidentes, FGTS com alíquota própria de 2%, INSS, IRRF e salário líquido.

O cálculo reaproveita a mesma ordem de processamento adotada nas simulações do empregado mensalista e horista: apuração da jornada, cálculo dos proventos, descontos de frequência, formação das bases de cálculo, INSS, IRRF, FGTS e salário líquido.

A diferença central do aprendiz não está na metodologia geral da folha, mas nas regras específicas do contrato de aprendizagem: categoria própria no eSocial, prazo determinado, limites de idade e jornada, vedação de prorrogação ou compensação de jornada, e FGTS reduzido para 2%.

## 2. Caso de Validação 03 - Empregado Aprendiz com Jornada de 30 Horas Semanais

### Dados de Entrada

| Parâmetro | Valor |
|---|---:|
| Tipo de contrato | Aprendiz |
| Categoria eSocial | 103 - Empregado Aprendiz |
| Tipo de contrato eSocial | 2 - Prazo determinado |
| Idade do empregado | 17 anos |
| Aprendiz com deficiência | Não |
| Modalidade de contratação | Direta |
| Jornada semanal | 30 horas |
| Jornada diária média | 5 horas |
| Dias úteis | 25 |
| Dias de descanso | 5 |
| Salário mínimo nacional usado na simulação | R$ 1.621,0000 |
| Jornada mensal legal de referência | 220 horas |
| Valor da hora mínima | R$ 7,3682 |
| Dependentes para IRRF | 0 |
| Horas extras | 0 horas |
| Horas noturnas | 0 horas |
| Faltas injustificadas | 1 dia |
| Atrasos | 1 hora |
| Percentual FGTS | 2,0000% |


## 3. Validações Específicas do Contrato de Aprendizagem

### 3.1 Validação de idade

O aprendiz deve ser maior de 14 anos e menor de 24 anos, salvo pessoa com deficiência, para quem não se aplica o limite máximo de idade.

No cenário:

```
Idade do aprendiz = 17 anos
Aprendiz com deficiência = Não
```

Resultado:

```
Contrato permitido
```

Base legal: CLT, art. 428; Decreto nº 9.579/2018.

### 3.2 Validação de prazo determinado

O contrato de aprendizagem é contrato especial por prazo determinado. O prazo máximo é de 2 anos, exceto para aprendiz com deficiência.

No eSocial, para admissões atuais, o empregado aprendiz é informado com:

```
codCateg = 103
tpContr = 2
dtTerm = obrigatório
```

Base legal: CLT, art. 428; Decreto nº 9.579/2018; leiautes do eSocial.

### 3.3 Validação de jornada

A jornada do aprendiz não pode exceder 6 horas diárias. O limite pode chegar a 8 horas apenas para aprendiz que concluiu o ensino fundamental, desde que as horas teóricas estejam incluídas.

No cenário:

```
Jornada diária média = 30,0000 / 6,0000
Jornada diária média = 5,0000 horas
```

Resultado:

```
Jornada válida
```

Base legal: CLT, art. 432; Decreto nº 9.579/2018, arts. 60 e 61.

### 3.4 Eventos vedados no cenário

Para o empregado aprendiz, são vedados eventos que contrariem a natureza do contrato de aprendizagem.

| Evento | Tratamento |
|---|---|
| Horas extras | Vedado, pois há proibição de prorrogação de jornada |
| Banco de horas | Vedado, pois há proibição de compensação de jornada |
| Compensação de jornada | Vedado |
| Adicional noturno para menor de 18 anos | Vedado |
| Periculosidade ou insalubridade para menor de 18 anos | Vedado |

No cenário:

```
Horas extras = 0,0000
Horas noturnas = 0,0000
Adicional de insalubridade = R$ 0,0000
Adicional de periculosidade = R$ 0,0000
```

Base legal: Constituição Federal, art. 7º, XXXIII; CLT, arts. 403, 404, 432 e 611-B, XXIII.

## 4. Jornada de Trabalho

A jornada diária média foi obtida pela divisão da jornada semanal por 6 dias de trabalho:

```
Jornada diária média = 30,0000 / 6,0000 = 5,0000 horas
```

As horas normais previstas no mês foram calculadas pela multiplicação dos dias úteis pela jornada diária média:

```
Horas normais previstas = 25,0000 * 5,0000 = 125,0000 horas
```

A falta injustificada correspondeu a uma jornada diária média:

```
Horas de falta = 1,0000 * 5,0000 = 5,0000 horas
```

As horas normais efetivamente trabalhadas foram:

```
Horas trabalhadas = 125,0000 - 5,0000 (falta) - 1,0000 (atraso)
Horas trabalhadas = 119,0000 horas
```

Base legal: CLT, arts. 428 e 432.

## 5. Desenvolvimento dos Cálculos

### 5.1 Valor da hora mínima do aprendiz

O contrato de aprendizagem garante ao aprendiz o salário mínimo-hora, salvo condição mais favorável.

Fórmula:

```
Valor da hora = Salário mínimo nacional / Jornada mensal legal de referência
```

Memória de cálculo:

```
Valor da hora = R$ 1.621,0000 / 220,0000
Valor da hora = R$ 7,3682
```

Resultado:

```
R$ 7,3682
```

Base legal: CLT, art. 428, §2º; Decreto nº 9.579/2018, art. 59.

### 5.2 Horas normais previstas

O valor das horas normais previstas foi calculado pela multiplicação da quantidade de horas normais pelo valor da hora:

```
Horas normais = 125,0000 * R$ 7,3682
Horas normais = R$ 921,0227
```

Resultado:

```
R$ 921,0227
```

Base legal: CLT, arts. 428 e 457.

### 5.3 Descanso Semanal Remunerado normal

Para empregado aprendiz remunerado por salário-hora, o DSR normal deve ser calculado de forma destacada, pois a garantia legal é o salário mínimo-hora.

Fórmula:

```
DSR normal = (Horas normais previstas / Dias úteis) * Dias de descanso * Valor da hora
```

Memória de cálculo:

```
DSR normal = (125,0000 / 25,0000) * 5,0000 * R$ 7,3682
DSR normal = 25,0000 * R$ 7,3682
DSR normal = R$ 184,2045
```

Resultado:

```
R$ 184,2045
```

Base legal: Lei nº 605/1949.

### 5.4 Horas extras

Não houve horas extras neste cenário. Para o aprendiz, horas extras não devem ser lançadas, pois a legislação veda prorrogação da jornada.

```
Horas extras = R$ 0,0000
```

Resultado:

```
R$ 0,0000
```

Base legal: CLT, art. 432; Decreto nº 9.579/2018, art. 61.

### 5.5 Adicional noturno

Não houve adicional noturno neste cenário. Como o empregado possui 17 anos, o trabalho noturno é vedado.

```
Adicional noturno = R$ 0,0000
```

Resultado:

```
R$ 0,0000
```

Base legal: Constituição Federal, art. 7º, XXXIII; CLT, art. 404.

### 5.6 Adicional de insalubridade ou periculosidade

Não houve adicional de insalubridade ou periculosidade neste cenário. Como o empregado possui 17 anos, o trabalho perigoso ou insalubre é vedado.

```
Adicional de insalubridade = R$ 0,0000
Adicional de periculosidade = R$ 0,0000
```

Resultado:

```
R$ 0,0000
```

Base legal: Constituição Federal, art. 7º, XXXIII; CLT, art. 611-B, XXIII.

### 5.7 Desconto por falta injustificada

O desconto da falta injustificada foi calculado pela quantidade de horas da jornada diária média:

```
Falta injustificada = 5,0000 * R$ 7,3682
Falta injustificada = R$ 36,8409
```

Resultado:

```
R$ 36,8409
```

Base legal: Lei nº 605/1949.

### 5.8 Desconto por atraso

O desconto por atraso foi calculado pela quantidade de horas de atraso:

```
Atraso = 1,0000 * R$ 7,3682
Atraso = R$ 7,3682
```

Resultado:

```
R$ 7,3682
```

Base legal: CLT, art. 457.

### 5.9 Perda do Descanso Semanal Remunerado

Considerando a falta injustificada, foi aplicado o desconto de um DSR correspondente à jornada diária média:

```
Perda de DSR = 5,0000 * R$ 7,3682 * 1,0000
Perda de DSR = R$ 36,8409
```

Resultado:

```
R$ 36,8409
```

Base legal: Lei nº 605/1949.

## 6. Formação das Bases de Cálculo

### 6.1 Total de proventos

```
Total de proventos =
R$ 921,0227
+ R$ 184,2045
+ R$ 0,0000
+ R$ 0,0000
+ R$ 0,0000
```

```
Total de proventos = R$ 1.105,2272
```

### 6.2 Total de descontos de frequência

```
Descontos de frequência =
R$ 36,8409
+ R$ 7,3682
+ R$ 36,8409
```

```
Descontos de frequência = R$ 81,0500
```

### 6.3 Base de INSS

O aprendiz é segurado empregado. Portanto, não há alíquota previdenciária própria de 5% neste cálculo; aplica-se a tabela progressiva normal do empregado.

```
Base INSS = Total de proventos - Descontos de frequência
Base INSS = R$ 1.105,2272 - R$ 81,0500
Base INSS = R$ 1.024,1772
```

Base legal: Lei nº 8.212/1991; Emenda Constitucional nº 103/2019.

### 6.4 Base de FGTS

A base do FGTS segue as verbas com incidência normal. A diferença do aprendiz é a alíquota de 2%.

```
Base FGTS = Total de proventos - Descontos de frequência
Base FGTS = R$ 1.105,2272 - R$ 81,0500
Base FGTS = R$ 1.024,1772
```

Base legal: Lei nº 8.036/1990, art. 15, §7º.

## 7. Encargos Apurados

### 7.1 INSS progressivo

O INSS foi calculado de forma progressiva pela tabela normal do empregado. Como a base ficou dentro da primeira faixa, aplicou-se apenas a alíquota de 7,5000%.

| Faixa | Memória | Valor |
|---|---|---:|
| Até R$ 1.621,0000 - 7,5000% | R$ 1.024,1772 * 7,5000% | R$ 76,8133 |
| De R$ 1.621,0100 a R$ 2.902,8400 - 9,0000% | R$ 0,0000 * 9,0000% | R$ 0,0000 |
| De R$ 2.902,8500 a R$ 4.354,2700 - 12,0000% | R$ 0,0000 * 12,0000% | R$ 0,0000 |
| De R$ 4.354,2800 até R$ 8.475,5500 - 14,0000% | R$ 0,0000 * 14,0000% | R$ 0,0000 |

```
Total INSS = R$ 76,8133 + R$ 0,0000 + R$ 0,0000 + R$ 0,0000
Total INSS = R$ 76,8133
```

Resultado:

```
INSS = R$ 76,8133
```

Base legal: Lei nº 8.212/1991; Emenda Constitucional nº 103/2019.

### 7.2 IRRF

#### Base legal

```
Base IRRF legal = Base INSS - INSS - Dedução por dependente
Base IRRF legal = R$ 1.024,1772 - R$ 76,8133 - R$ 0,0000
Base IRRF legal = R$ 947,3639
```

#### Base simplificada

```
Base IRRF simplificada = Base INSS - Desconto simplificado
Base IRRF simplificada = R$ 1.024,1772 - R$ 607,2000
Base IRRF simplificada = R$ 416,9772
```

Como a base simplificada apresentou menor valor tributável, ela foi utilizada para a verificação do imposto.

```
IRRF = R$ 0,0000
```

Resultado:

```
IRRF = R$ 0,0000
```

Base legal: Decreto nº 9.580/2018.

### 7.3 FGTS

O FGTS do aprendiz corresponde a encargo patronal e não é descontado do empregado. A alíquota aplicável é de 2%.

```
FGTS = Base FGTS * 2,0000%
FGTS = R$ 1.024,1772 * 0,0200
FGTS = R$ 20,4835
```

Resultado:

```
FGTS = R$ 20,4835
```

Base legal: Lei nº 8.036/1990, art. 15, §7º.

## 8. Resultado Final

| Descrição | Valor |
|---|---:|
| Horas normais | R$ 921,0227 |
| DSR normal | R$ 184,2045 |
| Horas extras | R$ 0,0000 |
| Adicional noturno | R$ 0,0000 |
| Adicional de insalubridade ou periculosidade | R$ 0,0000 |
| **Total de proventos** | **R$ 1.105,2272** |
| Falta injustificada | R$ 36,8409 |
| Atraso | R$ 7,3682 |
| Perda de DSR | R$ 36,8409 |
| INSS | R$ 76,8133 |
| IRRF | R$ 0,0000 |
| Outros descontos | R$ 0,0000 |
| **Total de descontos** | **R$ 157,8633** |
| **Salário líquido** | **R$ 947,3639** |

## 9. Bases Informativas

| Base / Encargo | Valor |
|---|---:|
| Base de cálculo do INSS | R$ 1.024,1772 |
| Base de cálculo do FGTS | R$ 1.024,1772 |
| FGTS do mês - aprendiz 2% | R$ 20,4835 |
| Base IRRF legal | R$ 947,3639 |
| Base IRRF simplificada | R$ 416,9772 |
| Base IRRF utilizada | R$ 416,9772 |

Conferência:

```
Salário líquido = Total de proventos - Total de descontos
Salário líquido = R$ 1.105,2272 - R$ 157,8633
Salário líquido = R$ 947,3639
```
