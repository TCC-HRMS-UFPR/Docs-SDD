# SIMULAÇÃO CÁLCULO DE FOLHA DE PAGAMENTO - EMPREGADO APRENDIZ

## 1. Introdução

Cálculo da folha de um aprendiz remunerado pelo salário-mínimo-hora, com as regras da configuração de demonstração do motor (`backend/src/main/resources/db/demo/02-folha-pagamento.sql`): salário pelas horas trabalhadas, repouso semanal remunerado (DSR), INSS, IRRF e FGTS de 2%.

Revisado em 21/11/2026 (D-35): a versão anterior descontava a perda do DSR por falta, que a configuração de demonstração não aplica. Os valores abaixo são conferidos pelo teste `SimulacoesFolhaDemonstracaoTest.aprendizPorHoraComFaltaEFgtsDeDoisPorCento`.

## 2. Caso de Validação 03 - Aprendiz com Falta e Atraso

### Dados de Entrada

| Parâmetro | Valor |
|---|---:|
| Tipo de contrato | Jovem aprendiz, remunerado por hora (`EH_HORISTA` = 1) |
| Valor da hora | salário mínimo / 220 (`REMUNERACAO` = R$ 1.621,00; `HORAS_MENSAIS` = 220) |
| Jornada semanal | 30 horas (5 horas por dia) |
| Dias úteis | 25 |
| Dias de repouso | 5 |
| Dependentes para IRRF | 0 |
| Horas trabalhadas | 119 horas |
| Horas extras e noturnas | 0 |
| FGTS | 2% |

```
Horas previstas = 25 × 5 = 125 horas
Horas trabalhadas = 125 − 5 (falta de 1 dia) − 1 (atraso) = 119 horas
```

Parâmetros de 2026 e fontes: os mesmos da simulação do mensalista. O FGTS de 2% do contrato de aprendizagem vem da Lei 8.036/1990, art. 15, § 7º; o salário mínimo hora garantido ao aprendiz, da CLT, art. 428, § 2º.

## 3. Desenvolvimento dos Cálculos

### 3.1 Valor da hora e salário

```
Valor da hora = 1.621,00 / 220 = 7,3681818182
Salário = 7,3681818182 × 119 = 876,8136363658 → R$ 876,81
```

### 3.2 DSR

```
DSR = 876,8136363658 × 5 / 25 = 175,3627 → R$ 175,36
```

Base legal: Lei 605/1949, art. 7º, "b".

### 3.3 Base do INSS e INSS

```
Base INSS = 876,81 + 175,36 = 1.052,17
INSS = 1.052,17 × 7,5% = 78,9128 → R$ 78,91
```

### 3.4 IRRF

```
Base IRRF = 1.052,17 − 607,20 (desconto simplificado) = 444,97
IRRF = 0,00 (abaixo da faixa de isenção)
```

### 3.5 FGTS

```
FGTS = 1.052,17 × 2% = 21,0434 → R$ 21,04 (informativo)
```

## 4. Resumo

| Rubrica | Proventos | Descontos |
|---|---:|---:|
| Salário (horas trabalhadas) | 876,81 | |
| DSR | 175,36 | |
| INSS | | 78,91 |
| IRRF | | 0,00 |
| **Totais** | **1.052,17** | **78,91** |
| **Salário líquido** | | **R$ 973,26** |

FGTS (informativo): R$ 21,04.

## 5. Observações

- No seed de demonstração, o aprendiz (Gabriel, contrato 10) é mensalista: 150 horas × R$ 7,37 = R$ 1.105,50. Esta simulação mostra o mesmo motor tratando o aprendiz por hora, só com valores do contrato diferentes.
- A perda do repouso da semana por falta não é aplicada.
- Vale-transporte não entra neste caso.
