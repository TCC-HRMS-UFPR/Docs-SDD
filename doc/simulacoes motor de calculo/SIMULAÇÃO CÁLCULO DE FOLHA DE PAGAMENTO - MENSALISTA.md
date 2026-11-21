# SIMULAÇÃO CÁLCULO DE FOLHA DE PAGAMENTO - EMPREGADO MENSALISTA

## 1. Introdução

Cálculo da folha de um empregado mensalista com as regras da configuração de demonstração do motor (`backend/src/main/resources/db/demo/02-folha-pagamento.sql`): salário mensal, horas extras, repouso semanal remunerado (DSR) sobre as horas extras, desconto de falta, INSS, IRRF com a redução de 2026 e FGTS.

Revisado em 21/11/2026 (D-35): a versão anterior descontava a perda do DSR por falta e calculava o IRRF sem a redução da Lei 15.270/2025. Os valores abaixo são conferidos pelo teste `SimulacoesFolhaDemonstracaoTest.mensalistaComHorasExtrasEFalta`, que lê as fórmulas do seed da demonstração.

## 2. Caso de Validação 01 - Empregado Mensalista com Horas Extras e Falta

### Dados de Entrada

| Parâmetro | Valor |
|---|---:|
| Regime de remuneração | Mensalista |
| Salário mensal (`REMUNERACAO`) | R$ 3.500,00 |
| Jornada mensal (`HORAS_MENSAIS`) | 220 horas |
| Dias úteis (`DIAS_UTEIS`) | 25 |
| Dias de repouso (`DIAS_REPOUSO`) | 5 |
| Dependentes para IRRF | 2 |
| Horas extras 50% | 12 horas |
| Faltas injustificadas | 1 dia |
| FGTS (`ALIQUOTA_FGTS`) | 8% |

### Parâmetros de 2026

| Parâmetro | Valor | Fonte |
|---|---:|---|
| Salário mínimo | R$ 1.621,00 | Decreto 12.797/2025 |
| INSS | 7,5% até 1.621,00; 9% até 2.902,84; 12% até 4.354,27; 14% até 8.475,55 | Portaria Interministerial MPS/MF 13/2026 |
| IRRF | isento até 2.428,80; 7,5% (−182,16); 15% (−394,16); 22,5% (−675,49); 27,5% (−908,73) | Receita Federal, Tributação de 2026 |
| Dedução por dependente | R$ 189,59 | Receita Federal |
| Desconto simplificado | R$ 607,20 | Receita Federal |
| Redução do IRRF | zera o imposto até R$ 5.000,00 de rendimentos | Lei 15.270/2025 (Receita Federal) |

## 3. Desenvolvimento dos Cálculos

### 3.1 Salário-hora

```
Salário-hora = 3.500,00 / 220 = 15,9090909091
```

Base legal: CLT, art. 64.

### 3.2 Salário com a falta

```
Falta = 3.500,00 × 1 / 30 = 116,6666666667
Salário = 3.500,00 − 116,6666666667 = 3.383,3333333333 → R$ 3.383,33
```

### 3.3 Horas extras a 50%

```
Horas extras = 15,9090909091 × 1,5 × 12 = 286,3636363636 → R$ 286,36
```

Base legal: Constituição Federal, art. 7º, XVI.

### 3.4 DSR sobre as horas extras

```
DSR = 286,36 × 5 / 25 = 57,272 → R$ 57,27
```

Base legal: Lei 605/1949, art. 7º, "a" (horas extras habituais integram o repouso).

### 3.5 Base do INSS e INSS

```
Base INSS = 3.383,33 + 286,36 + 57,27 = 3.726,96
INSS = 3.726,96 × 12% − 111,4002 = 335,8350 → R$ 335,84
```

A parcela a deduzir (111,4002) reproduz o cálculo progressivo faixa a faixa: 1.621,00 × 7,5% + (2.902,84 − 1.621,00) × 9% + (3.726,96 − 2.902,84) × 12% = 335,835.

### 3.6 IRRF

```
Deduções legais = 335,84 + 2 × 189,59 = 715,02  (maior que o desconto simplificado de 607,20)
Base IRRF = 3.726,96 − 715,02 = 3.011,94
Imposto pela tabela = 3.011,94 × 15% − 394,16 = 57,631
Redução (rendimentos de 3.726,96, até 5.000,00) = 57,631
IRRF = 0,00
```

### 3.7 FGTS

```
FGTS = 3.726,96 × 8% = 298,1568 → R$ 298,16 (informativo, não desconta do empregado)
```

## 4. Resumo

| Rubrica | Proventos | Descontos |
|---|---:|---:|
| Salário | 3.383,33 | |
| Horas extras 50% | 286,36 | |
| DSR | 57,27 | |
| INSS | | 335,84 |
| IRRF | | 0,00 |
| **Totais** | **3.726,96** | **335,84** |
| **Salário líquido** | | **R$ 3.391,12** |

FGTS (informativo): R$ 298,16.

## 5. Observações

- A falta desconta só o dia (1/30 do salário). A perda do repouso da semana (Lei 605/1949, art. 6º) não faz parte da configuração de demonstração.
- Vale-transporte, insalubridade e auxílios não entram neste caso.
- O motor arredonda cada rubrica a centavos (HALF_EVEN) antes de usá-la nas bases; os valores intermediários seguem com 10 casas.
