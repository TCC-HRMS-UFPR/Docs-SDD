# SIMULAÇÃO CÁLCULO DE FOLHA DE PAGAMENTO - EMPREGADO HORISTA

## 1. Introdução

Cálculo da folha de um empregado horista com as regras da configuração de demonstração do motor (`backend/src/main/resources/db/demo/02-folha-pagamento.sql`): salário pelas horas trabalhadas, horas extras, adicional noturno, repouso semanal remunerado (DSR) sobre as horas e os adicionais, INSS, IRRF com a redução de 2026 e FGTS.

Revisado em 21/11/2026 (D-35): a versão anterior tinha horas extras de 100% e calculava o DSR sobre as horas previstas; a configuração de demonstração não tem horas extras de 100% e calcula o DSR sobre as horas efetivamente trabalhadas. Os valores abaixo são conferidos pelo teste `SimulacoesFolhaDemonstracaoTest.horistaComHorasExtrasAdicionalNoturnoEFalta`.

## 2. Caso de Validação 02 - Empregado Horista com Horas Extras, Adicional Noturno e Falta

### Dados de Entrada

| Parâmetro | Valor |
|---|---:|
| Regime de remuneração | Horista (`EH_HORISTA` = 1) |
| Valor da hora | R$ 18,00 (`REMUNERACAO` = 18,00 × 220 = R$ 3.960,00; `HORAS_MENSAIS` = 220) |
| Jornada semanal | 44 horas |
| Dias úteis | 25 |
| Dias de repouso | 5 |
| Dependentes para IRRF | 1 |
| Horas trabalhadas | 174 horas |
| Horas extras 50% | 10 horas |
| Horas noturnas | 12 horas |
| FGTS | 8% |

As horas trabalhadas já descontam a falta e os atrasos do mês:

```
Jornada diária média = 44 / 6 = 7,3333 horas
Horas previstas = 25 × 7,3333 = 183,3333 horas
Horas trabalhadas = 183,3333 − 7,3333 (falta de 1 dia) − 2,0000 (atrasos) = 174,0000 horas
```

Os parâmetros de 2026 (salário mínimo, INSS, IRRF, dedução por dependente, desconto simplificado e redução da Lei 15.270/2025) são os mesmos da simulação do mensalista.

## 3. Desenvolvimento dos Cálculos

### 3.1 Salário-hora e salário

```
Salário-hora = 3.960,00 / 220 = 18,00
Salário = 18,00 × 174 = R$ 3.132,00
```

### 3.2 Horas extras a 50%

```
Horas extras = 18,00 × 1,5 × 10 = R$ 270,00
```

Base legal: Constituição Federal, art. 7º, XVI.

### 3.3 Adicional noturno

```
Adicional noturno = 18,00 × 20% × 12 = R$ 43,20
```

Base legal: CLT, art. 73.

### 3.4 DSR

Para o horista, o repouso remunera as horas da semana e os adicionais habituais.

```
DSR = (3.132,00 + 270,00 + 43,20) × 5 / 25 = 689,04
```

Base legal: Lei 605/1949, art. 7º, "b".

### 3.5 Base do INSS e INSS

```
Base INSS = 3.132,00 + 689,04 + 270,00 + 43,20 = 4.134,24
INSS = 4.134,24 × 12% − 111,4002 = 384,7086 → R$ 384,71
```

### 3.6 IRRF

```
Deduções legais = 384,71 + 1 × 189,59 = 574,30  (menor que o desconto simplificado)
Base IRRF = 4.134,24 − 607,20 = 3.527,04
Imposto pela tabela = 3.527,04 × 15% − 394,16 = 134,896
Redução (rendimentos de 4.134,24, até 5.000,00) = 134,896
IRRF = 0,00
```

### 3.7 FGTS

```
FGTS = 4.134,24 × 8% = 330,7392 → R$ 330,74 (informativo)
```

## 4. Resumo

| Rubrica | Proventos | Descontos |
|---|---:|---:|
| Salário (horas trabalhadas) | 3.132,00 | |
| Horas extras 50% | 270,00 | |
| Adicional noturno | 43,20 | |
| DSR | 689,04 | |
| INSS | | 384,71 |
| IRRF | | 0,00 |
| **Totais** | **4.134,24** | **384,71** |
| **Salário líquido** | | **R$ 3.749,53** |

FGTS (informativo): R$ 330,74.

## 5. Observações

- Horas extras de 100% (domingos e feriados) e outros percentuais não fazem parte da configuração de demonstração; poderiam ser acrescentados como novas entradas e fórmulas.
- A falta e os atrasos reduzem as horas trabalhadas; a perda do repouso da semana não é aplicada.
- Vale-transporte não entra neste caso.
