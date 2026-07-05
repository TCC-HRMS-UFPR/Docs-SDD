# SIMULAÇÃO CÁLCULO DE RESCISÃO DE CONTRATO DE TRABALHO

## 1. Introdução

Regras necessárias para cálculo de rescisão de contrato de trabalho em folha de pagamento.

O objetivo é consolidar a memória de cálculo rescisória, considerando os parâmetros legais voláteis previamente cadastrados por competência.

O cálculo reaproveita a mesma metodologia das simulações existentes de mensalista, horista e aprendiz:

- Para empregado mensalista, o saldo de salário, faltas, atrasos, DSR, adicionais e bases seguem as fórmulas da simulação do mensalista.
- Para empregado horista, o saldo de salário e o DSR normal devem respeitar a apuração por horas, conforme a simulação do horista.
- Para empregado aprendiz remunerado por salário-hora, o saldo, DSR, vedações de jornada e FGTS de 2% seguem a simulação do aprendiz.

Não há redefinição do cálculo mensal de salário, férias gozadas ou folha normal. O foco é somente o que muda ou precisa ser combinado para calcular a rescisão.

## 2. Premissas de cálculo

### 2.1 Parâmetros legais voláteis

Não fixar valores estáticos para:

- Tabela de INSS do segurado empregado;
- Tabela mensal de IRRF;
- Tabela exclusiva de IRRF do 13º salário, quando houver diferenciação normativa;
- Dedução por dependente;
- Desconto simplificado mensal;
- Salário mínimo nacional;
- Piso salarial normativo;
- Teto de salário-família;
- Regras específicas de ACT/CCT.

Esses valores devem ser tratados por competência.

Fontes obrigatórias dos parâmetros:

- INSS: Portaria Interministerial MPS/MF vigente.
- IRRF: Receita Federal, tabela de incidência mensal e deduções vigentes.
- FGTS: Lei nº 8.036/1990 e Manual/portal FGTS Digital.
- eSocial: Manual de Orientação do eSocial e leiautes vigentes.
- Salário mínimo: ato federal vigente.
- ACT/CCT: instrumento coletivo aplicável à categoria.

### 2.2 Parâmetros usados nas simulações

As simulações usam os seguintes parâmetros somente para demonstrar o método:

| Parâmetro | Valor usado |
|---|---:|
| Alíquota da primeira faixa do INSS | 7,5000% |
| IRRF mensal - faixa de isenção 2026 | Até R$ 2.428,80 |
| IRRF mensal - maior faixa 2026 | 27,5000% |
| IRRF mensal - parcela a deduzir da maior faixa 2026 | R$ 908,73 |
| Dedução mensal por dependente | R$ 189,59 |
| Desconto simplificado mensal | R$ 607,20 |
| FGTS empregado geral | 8,0000% |
| FGTS aprendiz | 2,0000% |

Observação técnica:

```
As bases de INSS dos exemplos foram escolhidas para permanecer na primeira faixa.
Se qualquer exemplo for alterado para ultrapassar a primeira faixa, o cálculo deve
usar a tabela progressiva vigente.
```

### 2.3 Arredondamento

Calcular com precisão decimal durante a memória de cálculo e arredondar somente no lançamento final de cada rubrica.

Critério recomendado:

```
Valores monetários finais = 2 casas decimais
Percentuais internos = no mínimo 4 casas decimais
Médias e bases intermediárias = não arredondar prematuramente
```

Quando houver divergência de centavos entre:

- soma de rubricas arredondadas; e
- total calculado sem arredondamento intermediário;

preservar a soma dos lançamentos finais apresentados no demonstrativo.

## 3. Dados de entrada obrigatórios

Dados necessários antes do cálculo da rescisão:

| Grupo | Dados obrigatórios |
|---|---|
| Vínculo | Data de admissão, tipo de contrato, categoria eSocial, jornada, regime de remuneração |
| Desligamento | Data do último dia trabalhado, motivo, iniciativa, tipo de aviso prévio |
| Remuneração | Salário base, salário-hora, médias de variáveis, adicionais fixos, comissões |
| Férias | Períodos aquisitivos, períodos gozados, abonos, faltas injustificadas, férias vencidas |
| 13º salário | Avos no ano, adiantamentos já pagos, médias variáveis do ano |
| Encargos | Tabelas vigentes de INSS e IRRF, dependentes, pensão judicial, FGTS anterior |
| Descontos | Adiantamentos, vale-transporte, benefícios, empréstimos, aviso não cumprido, danos autorizados |
| Restrições | Estabilidade, afastamentos, ACT/CCT, decisão judicial, PDV, sucessão, reintegração |

Validação obrigatória:

```
Data de desligamento >= data de admissão
Motivo de desligamento compatível com tipo de contrato
Tabela legal vigente cadastrada para a competência da rescisão
Períodos aquisitivos de férias sem sobreposição
Adiantamento de 13º não superior ao 13º devido no ano
Descontos autorizados compatíveis com CLT, art. 462
```

## 4. Conceitos do cálculo rescisório

### 4.1 Data de desligamento

Para cálculo trabalhista e eSocial, a data de desligamento é o último dia efetivamente trabalhado.

No eSocial S-2299:

```
dtDeslig = último dia trabalhado
```

Se houver aviso prévio indenizado pago pelo empregador:

```
indPagtoAPI = S
dtProjFimAPI = data projetada do fim do aviso prévio indenizado
```

A projeção do aviso não altera o último dia trabalhado, mas impacta:

- avos de 13º salário;
- avos de férias proporcionais;
- tempo de serviço;
- data projetada a ser registrada no evento de desligamento.

### 4.2 Verbas salariais e verbas indenizatórias

| Natureza | Exemplos | Entra no líquido da rescisão | Incide INSS | Incide FGTS |
|---|---|:---:|:---:|:---:|
| Salarial | Saldo de salário, aviso trabalhado, adicionais, comissões | Sim | Sim | Sim |
| 13º salário | 13º proporcional ou integral em rescisão | Sim | Sim, em base separada | Sim |
| Indenizatória | Férias indenizadas, 1/3 indenizado, multa FGTS, art. 479 CLT | Sim ou via FGTS | Não | Não, salvo aviso indenizado |
| Aviso indenizado | Aviso pago sem trabalho | Sim | Não | Sim |

Regra:

```
Cada rubrica deve possuir incidências próprias de INSS, IRRF e FGTS.
Não deduzir incidência pela descrição textual da verba.
Usar cadastro de rubricas parametrizado e validado.
```

## 5. Modalidades de rescisão

### 5.1 Matriz principal de verbas devidas

Legenda:

- Sim = verba devida integralmente;
- Não = verba não devida;
- Cond. = depende de condição documentada;
- 50% = devida pela metade.

| Modalidade | Saldo salário | Aviso prévio | 13º prop. | Férias vencidas + 1/3 | Férias prop. + 1/3 | Multa FGTS | Saque FGTS | Seguro-desemprego |
|---|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| Dispensa sem justa causa | Sim | Sim | Sim | Sim | Sim | 40% | Sim | Cond. |
| Rescisão indireta | Sim | Sim | Sim | Sim | Sim | 40% | Sim | Cond. |
| Pedido de demissão | Sim | Cond. | Sim | Sim | Sim | Não | Não | Não |
| Dispensa com justa causa | Sim | Não | Não | Sim | Não | Não | Não | Não |
| Acordo entre empregado e empregador | Sim | 50% se indenizado | Sim | Sim | Sim | 20% | Até 80% | Não |
| Término normal de contrato determinado | Sim | Não | Sim | Sim | Sim | Não | Cond. | Não automático |
| Rescisão antecipada pelo empregador em contrato determinado | Sim | Não, salvo cláusula assecuratória | Sim | Sim | Sim | 40% se sem justa causa | Sim | Cond. |
| Rescisão antecipada pelo empregado em contrato determinado | Sim | Não | Sim | Sim | Sim | Não | Não | Não |
| Culpa recíproca reconhecida | Sim | 50% | 50% | Sim | 50% | 20% | Cond. | Não automático |
| Força maior reconhecida | Sim | Cond. | Sim | Sim | Sim | 20% | Cond. | Não automático |
| Morte do empregado | Sim | Não | Sim | Sim | Sim | Não | Dependentes | Não |

### 5.2 Dispensa sem justa causa

Ocorre por iniciativa do empregador sem falta grave do empregado.

Verbas devidas:

- saldo de salário;
- aviso prévio trabalhado ou indenizado;
- 13º proporcional;
- férias vencidas, se houver;
- férias proporcionais;
- 1/3 constitucional sobre férias;
- FGTS do mês da rescisão;
- FGTS sobre 13º proporcional;
- FGTS sobre aviso indenizado;
- multa de 40% do FGTS;
- liberação para saque do FGTS;
- guias/documentos para seguro-desemprego, se o empregado preencher requisitos da Lei nº 7.998/1990.

### 5.3 Rescisão indireta

É a ruptura do contrato por falta grave do empregador, reconhecida judicialmente ou formalizada conforme procedimento adotado pela empresa.

Para cálculo:

```
Tratar como dispensa sem justa causa.
```

Verbas devidas:

- mesmas verbas da dispensa sem justa causa;
- multa de 40% do FGTS;
- aviso prévio;
- férias proporcionais;
- 13º proporcional.

### 5.4 Pedido de demissão

Ocorre por iniciativa do empregado.

Verbas devidas:

- saldo de salário;
- 13º proporcional;
- férias vencidas, se houver;
- férias proporcionais;
- 1/3 constitucional sobre férias.

Aviso prévio no pedido:

```
Se o empregado cumprir aviso: não há desconto.
Se o empregador dispensar o cumprimento: não há desconto.
Se o empregado não cumprir e o empregador não dispensar: descontar até 30 dias de salário.
```

Regra:

```
No pedido de demissão, não aplicar aviso proporcional de até 90 dias contra o empregado.
O desconto por aviso não cumprido deve ser limitado a 30 dias de salário.
```

### 5.5 Dispensa com justa causa

Ocorre por falta grave do empregado.

Verbas devidas:

- saldo de salário;
- férias vencidas adquiridas, se houver;
- 1/3 constitucional sobre férias vencidas.

Verbas não devidas:

- aviso prévio;
- 13º proporcional;
- férias proporcionais;
- multa FGTS;
- saque FGTS;
- seguro-desemprego.

Férias vencidas:

```
Período aquisitivo completo e não gozado deve ser pago mesmo na justa causa.
Se o período concessivo também estiver vencido, pagar em dobro.
```

### 5.6 Acordo entre empregado e empregador

Base legal: CLT, art. 484-A.

Verbas devidas:

- saldo de salário;
- 13º proporcional;
- férias vencidas, se houver;
- férias proporcionais;
- 1/3 constitucional;
- metade do aviso prévio, se indenizado;
- multa de FGTS de 20%;
- saque de até 80% do saldo do FGTS.

Verbas não devidas:

- seguro-desemprego.

Fórmula do aviso indenizado no acordo:

```
Aviso indenizado no acordo = Valor do aviso prévio integral * 50%
```

### 5.7 Contrato por prazo determinado e contrato de experiência

O contrato por prazo determinado inclui contrato de experiência.

No término normal do prazo:

- saldo de salário;
- 13º proporcional;
- férias proporcionais;
- férias vencidas, se houver;
- 1/3 constitucional;
- FGTS do mês e do 13º proporcional;
- sem aviso prévio;
- sem multa de 40% do FGTS.

Na rescisão antecipada sem cláusula assecuratória por iniciativa do empregador:

```
Indenização CLT art. 479 = 50% da remuneração a que o empregado teria direito até o fim do contrato
```

Na rescisão antecipada por iniciativa do empregado:

```
Desconto CLT art. 480 = prejuízo comprovado causado ao empregador
Limite do desconto = valor que seria devido ao empregado pelo art. 479
```

Se houver cláusula assecuratória do direito recíproco de rescisão antecipada:

```
Aplicar regras de contrato por prazo indeterminado.
```

### 5.8 Aprendiz

O contrato de aprendizagem é contrato especial por prazo determinado.

Regras específicas:

- categoria eSocial própria;
- FGTS de 2%;
- prazo máximo legal, salvo aprendiz com deficiência;
- jornada limitada;
- horas extras, banco de horas e compensação são vedados;
- para menor de 18 anos, trabalho noturno, perigoso ou insalubre é vedado.

Hipóteses de extinção específicas do contrato de aprendizagem:

- término do prazo;
- desempenho insuficiente ou inadaptação;
- falta disciplinar grave;
- ausência injustificada à escola que implique perda do ano letivo;
- pedido do aprendiz.

Regra de cálculo:

```
Usar a matriz do contrato por prazo determinado.
Se a causa equivaler a falta grave, usar matriz de justa causa.
Não aplicar automaticamente indenização dos arts. 479 e 480 da CLT nas hipóteses legais próprias da aprendizagem.
```

O cálculo do saldo de salário do aprendiz deve reaproveitar a simulação do aprendiz:

```
Valor da hora = salário mínimo nacional ou piso aplicável / jornada mensal de referência
Horas devidas = horas trabalhadas + DSR normal - faltas - atrasos
FGTS = base FGTS * 2%
```

### 5.9 Estagiário

Estágio não é contrato de emprego quando observada a Lei nº 11.788/2008.

Não aplicar verbas celetistas:

- aviso prévio;
- 13º salário;
- férias celetistas;
- multa FGTS;
- FGTS mensal;
- INSS obrigatório de empregado.

Verbas a apurar no encerramento do termo de compromisso:

- saldo de bolsa-auxílio;
- auxílio-transporte devido até a data de encerramento;
- recesso remunerado não gozado, proporcional ou integral;
- descontos autorizados no termo.

Fórmula do recesso remunerado proporcional:

```
Recesso proporcional = Bolsa mensal * Meses de estágio / 12
```

Meses de estágio:

```
Contar 1/12 por mês com pelo menos 15 dias de vigência do termo.
```


### 5.11 Trabalho intermitente

No trabalho intermitente, as parcelas de férias proporcionais, 13º proporcional, repouso semanal remunerado e adicionais podem ter sido pagas ao final de cada período de prestação de serviço.

Antes de calcular a rescisão:

```
Verificar convocações aceitas e pagas
Verificar se férias proporcionais e 13º já foram quitados por convocação
Evitar pagar novamente verbas já quitadas
Apurar apenas saldo pendente e diferenças
```

No eSocial S-2299, o evento de desligamento possui grupo próprio para informações relativas ao trabalho intermitente quando a categoria do trabalhador exigir.

## 6. Ordem obrigatória do cálculo

O cálculo deve seguir a ordem abaixo.

```
ETAPA 1  -> Validar dados do vínculo e motivo do desligamento
ETAPA 2  -> Definir datas: desligamento, aviso e projeção
ETAPA 3  -> Calcular aviso prévio aplicável
ETAPA 4  -> Calcular avos de 13º salário
ETAPA 5  -> Calcular períodos de férias vencidas e proporcionais
ETAPA 6  -> Calcular saldo de salário e variáveis do período
ETAPA 7  -> Calcular aviso indenizado, se houver
ETAPA 8  -> Calcular 13º proporcional e descontar adiantamentos
ETAPA 9  -> Calcular férias indenizadas e 1/3
ETAPA 10 -> Calcular indenizações legais
ETAPA 11 -> Formar bases de INSS, IRRF e FGTS
ETAPA 12 -> Calcular descontos legais
ETAPA 13 -> Calcular FGTS rescisório e multa
ETAPA 14 -> Aplicar demais descontos autorizados
ETAPA 15 -> Apurar líquido e bases informativas
```

Não calcular INSS, IRRF ou FGTS antes de concluir todas as verbas que compõem suas bases.

## 7. Fórmulas detalhadas

### 7.1 Aviso prévio proporcional

Para dispensa sem justa causa, rescisão indireta e demais hipóteses em que o aviso seja devido ao empregado:

```
Dias de aviso = 30 + (Anos completos de serviço * 3)
Limite máximo = 90 dias
```

Aplicar:

```
Dias de aviso = mínimo(Dias de aviso calculados, 90)
```

Exemplos:

| Tempo de serviço | Dias de aviso |
|---|---:|
| Menos de 1 ano | 30 |
| 1 ano completo | 33 |
| 2 anos completos | 36 |
| 5 anos completos | 45 |
| 10 anos completos | 60 |
| 20 anos completos ou mais | 90 |

Valor do aviso indenizado:

```
Valor diário = Remuneração base do aviso / 30
Aviso indenizado = Valor diário * Dias de aviso
```

No acordo do art. 484-A:

```
Aviso indenizado no acordo = Aviso indenizado integral * 50%
```

No pedido de demissão sem cumprimento:

```
Desconto aviso pedido = Salário base / 30 * Dias não cumpridos
Limite = Salário base / 30 * 30
```

### 7.2 Projeção do aviso indenizado

Quando o empregador indeniza o aviso:

```
Data projetada = Data de desligamento + Dias de aviso
```

Usar a data projetada para:

- contar avos de 13º;
- contar avos de férias proporcionais;
- verificar aquisição de novo período de férias;
- preencher campo de projeção no eSocial, quando exigido.

Exemplo:

```
Data de desligamento = 10/07/2026
Dias de aviso = 36
Data projetada = 15/08/2026
```

### 7.3 Saldo de salário - mensalista

Para mensalista:

```
Valor diário = Salário mensal / 30
Saldo de salário = Valor diário * Dias trabalhados no mês da rescisão
```

Dias trabalhados:

```
Contar do dia 1 até a data de desligamento, inclusive.
```

Se o aviso for trabalhado:

```
A data de desligamento é o último dia do aviso trabalhado.
O saldo de salário do mês da rescisão já remunera os dias do aviso trabalhado dentro da competência.
```

### 7.4 Saldo de salário - horista

Para horista, não usar salário mensal dividido por 30.

Reaproveitar a lógica da simulação do horista:

```
Saldo horista = Horas normais trabalhadas * Valor da hora
              + DSR normal proporcional
              + Horas extras
              + DSR sobre variáveis
              + Adicionais devidos
              - Faltas
              - Atrasos
              - Perda de DSR
```

O saldo de salário do horista deve compor:

- base de INSS;
- base de IRRF;
- base de FGTS.

### 7.5 Saldo de salário - aprendiz

Para aprendiz remunerado por salário-hora:

```
Saldo aprendiz = Horas trabalhadas * Valor da hora
               + DSR normal proporcional
               - Faltas
               - Atrasos
               - Perda de DSR
```

Validações específicas:

```
Horas extras = vedadas
Banco de horas = vedado
Compensação de jornada = vedada
FGTS = base FGTS * 2%
```

### 7.6 Variáveis no mês da rescisão

Variáveis devidas até a data de desligamento devem entrar no saldo rescisório.

Exemplos:

- horas extras;
- adicional noturno;
- DSR sobre horas extras;
- DSR sobre adicional noturno;
- comissões;
- prêmios salariais habituais;
- adicional de insalubridade;
- adicional de periculosidade;
- adicional de transferência;
- gratificação de função.

Regra:

```
Se a verba integraria a folha mensal, ela também integra o saldo rescisório proporcional.
```

### 7.7 13º salário proporcional

Fórmula:

```
13º proporcional bruto = Base do 13º * Avos de 13º / 12
13º líquido da rubrica = 13º proporcional bruto - Adiantamento de 13º já pago no ano
```

Contagem dos avos:

```
Contar 1 avo para cada mês civil com pelo menos 15 dias de vínculo.
Incluir dias de aviso prévio indenizado projetado.
```

Para cada mês:

```
Dias de vínculo no mês = dias trabalhados + dias projetados pelo aviso + dias de afastamento que contam como serviço
Se dias de vínculo no mês >= 15, contar 1 avo
```

Não contar como avo do empregador:

- mês com menos de 15 dias de vínculo;
- período em benefício previdenciário por doença comum sem dias suficientes pagos pela empresa;
- suspensão contratual sem contagem legal como tempo de serviço.

Contar como avo:

- aviso prévio indenizado;
- licença-maternidade;
- afastamento acidentário, conforme regra legal e parametrização previdenciária;
- primeiros 15 dias de afastamento por doença comum pagos pela empresa;
- férias gozadas;
- faltas justificadas.

### 7.8 Férias vencidas

Férias vencidas são períodos aquisitivos completos ainda não gozados.

Fórmula de férias simples:

```
Férias vencidas simples = Base de férias * Dias de direito / 30
1/3 constitucional = Férias vencidas simples / 3
Total = Férias vencidas simples + 1/3 constitucional
```

Se o período concessivo estiver encerrado:

```
Férias vencidas em dobro = Base de férias * 2 * Dias de direito / 30
1/3 constitucional = Férias vencidas em dobro / 3
Total = Férias vencidas em dobro + 1/3 constitucional
```

Tabela de dias de direito por faltas injustificadas no período aquisitivo:

| Faltas injustificadas | Dias de férias |
|---:|---:|
| 0 a 5 | 30 |
| 6 a 14 | 24 |
| 15 a 23 | 18 |
| 24 a 32 | 12 |
| Mais de 32 | 0 |

### 7.9 Férias proporcionais

Fórmula:

```
Férias proporcionais = Base de férias * Avos de férias / 12 * Dias de direito / 30
1/3 constitucional = Férias proporcionais / 3
Total férias proporcionais = Férias proporcionais + 1/3 constitucional
```

Contagem dos avos:

```
Contar 1 avo para cada mês ou fração superior ou igual a 15 dias no período aquisitivo em aberto.
Incluir a projeção do aviso prévio indenizado quando aplicável.
```

Não pagar férias proporcionais:

```
Dispensa com justa causa.
```

### 7.10 Múltiplos períodos aquisitivos

Processar férias em ordem cronológica.

Para cada período:

```
1. Verificar se período aquisitivo está completo
2. Verificar se houve gozo parcial ou integral
3. Verificar faltas injustificadas
4. Verificar perda do direito por afastamento superior ao limite legal
5. Verificar se período concessivo venceu
6. Calcular simples ou em dobro
```

Regra:

```
Não somar todos os períodos em uma única base sem demonstrativo.
Cada período deve gerar memória própria.
```

### 7.11 Perda do direito de férias por afastamento

Invalidar o período aquisitivo de férias quando ocorrer hipótese legal de perda do direito.

Caso relevante para rescisão:

```
Empregado que, no curso do período aquisitivo, recebeu benefício previdenciário de acidente de trabalho ou auxílio-doença por mais de 6 meses, ainda que descontínuos, perde o direito às férias daquele período.
```

Regra:

```
Se dias_afastamento_previdenciario_no_periodo > 180:
    dias_direito_ferias_periodo = 0
    iniciar novo período aquisitivo no retorno
```

### 7.12 Indenização do art. 479 da CLT

Aplicável na rescisão antecipada do contrato por prazo determinado, por iniciativa do empregador, sem cláusula assecuratória e sem justa causa.

Fórmula:

```
Remuneração restante = Remuneração diária * Dias restantes até o termo final
Indenização art. 479 = Remuneração restante * 50%
```

Essa verba possui natureza indenizatória.

### 7.13 Desconto do art. 480 da CLT

Aplicável quando o empregado rescinde antecipadamente contrato por prazo determinado e causa prejuízo ao empregador.

Fórmula:

```
Desconto art. 480 = Prejuízo comprovado
Limite = Indenização que seria devida pelo art. 479
Desconto aplicado = mínimo(Prejuízo comprovado, Limite)
```

Validação:

```
Não aplicar desconto automático sem valor de prejuízo informado e fundamentado.
```

### 7.14 Indenização por estabilidade

Antes da dispensa sem justa causa, verificar estabilidade.

Exemplos:

- gestante;
- acidente de trabalho;
- dirigente sindical;
- membro eleito da CIPA;
- estabilidade prevista em ACT/CCT;
- estabilidade pré-aposentadoria prevista em ACT/CCT.

Regra:

```
Se houver estabilidade ativa, bloquear dispensa sem justa causa ou exigir motivo/autorização judicial/indenização substitutiva.
```

Indenização substitutiva:

```
Indenização estabilidade = Remuneração mensal * Meses restantes de estabilidade
                         + reflexos definidos juridicamente ou por ACT/CCT
```

Não calcular automaticamente sem regra definida para a estabilidade.

## 8. Bases de encargos e descontos

### 8.1 Base de INSS mensal na rescisão

Compõem a base de INSS mensal:

- saldo de salário;
- aviso prévio trabalhado;
- horas extras;
- DSR sobre variáveis;
- adicional noturno;
- insalubridade;
- periculosidade;
- comissões;
- outras verbas salariais.

Não compõem a base de INSS mensal:

- aviso prévio indenizado;
- férias indenizadas;
- 1/3 sobre férias indenizadas;
- multa FGTS;
- indenização do art. 479 da CLT;
- indenização de estabilidade;
- abonos indenizatórios sem incidência legal.

Fórmula:

```
Base INSS mensal = Soma das verbas salariais da rescisão
INSS mensal = aplicar tabela progressiva vigente sobre Base INSS mensal
```

### 8.2 Base de INSS do 13º salário

O 13º salário possui base separada.

Fórmula:

```
Base INSS 13º = 13º proporcional bruto
INSS 13º = aplicar tabela progressiva vigente sobre Base INSS 13º
```

Não somar:

```
Base INSS mensal + Base INSS 13º
```

### 8.3 Base de IRRF mensal na rescisão

Regra adotada:

```
Base IRRF mensal = Verbas tributáveis mensais
                 - INSS mensal
                 - Dependentes
                 - Pensão alimentícia judicial
```

Alternativa quando houver desconto simplificado mensal vigente:

```
Base IRRF simplificada = Verbas tributáveis mensais - Desconto simplificado mensal
```

Regra:

```
Comparar o cálculo legal com deduções e o cálculo simplificado.
Aplicar o método mais favorável ao empregado.
```

Verbas tributáveis mensais consideradas:

- saldo de salário;
- aviso prévio trabalhado;
- aviso prévio indenizado, conforme cadastro da rubrica;
- adicionais salariais;
- comissões;
- outras verbas salariais tributáveis.

Não compõem a base de IRRF mensal:

- férias indenizadas;
- 1/3 sobre férias indenizadas;
- multa FGTS;
- indenizações legais sem natureza remuneratória.

### 8.4 Base de IRRF do 13º salário

Fórmula:

```
Base IRRF 13º = 13º proporcional bruto
              - INSS 13º
              - Dependentes
              - Pensão alimentícia judicial incidente sobre 13º
```

Aplicar tabela exclusiva do 13º, quando a parametrização fiscal diferenciar, ou a tabela mensal aplicável ao 13º conforme norma vigente.

### 8.5 Redução mensal do IRRF

Quando a legislação vigente trouxer redução mensal do imposto, aplicar após o cálculo do IRRF bruto.

Modelo parametrizável:

```
IRRF bruto = Base IRRF * Alíquota - Parcela a deduzir
Redução legal = função definida pela Receita Federal para a competência
IRRF devido = máximo(IRRF bruto - Redução legal, 0)
```

Para as simulações:

```
Quando a base tributável mensal for inferior à faixa de isenção, IRRF = R$ 0,00.
Quando a base tributável mensal for superior ao limite de redução, redução = R$ 0,00.
```

### 8.6 Base de FGTS

Compõem a base de FGTS:

- saldo de salário;
- aviso prévio trabalhado;
- aviso prévio indenizado;
- 13º proporcional;
- variáveis salariais;
- DSR sobre variáveis.

Não compõem a base de FGTS:

- férias indenizadas;
- 1/3 sobre férias indenizadas;
- multa FGTS;
- indenização art. 479 CLT;
- indenização de estabilidade.

Fórmula:

```
Base FGTS rescisão = verbas com incidência de FGTS
FGTS rescisão = Base FGTS rescisão * Alíquota FGTS
```

Alíquotas:

```
Empregado geral = 8%
Aprendiz = 2%
Doméstico = tratado conforme LC 150/2015
```

### 8.7 Multa do FGTS

Dispensa sem justa causa:

```
Base multa FGTS = Saldo FGTS anterior para fins rescisórios + FGTS rescisório devido
Multa FGTS = Base multa FGTS * 40%
```

Acordo do art. 484-A:

```
Multa FGTS = Base multa FGTS * 20%
```

Força maior ou culpa recíproca reconhecida:

```
Multa FGTS = Base multa FGTS * 20%
```

Regra de entrada:

```
Distinguir saldo FGTS anterior já atualizado de saldo FGTS anterior sem os depósitos rescisórios.
Se o saldo informado já incluir os depósitos rescisórios, não somar novamente.
```

### 8.8 Descontos permitidos

Descontos possíveis:

- INSS;
- IRRF;
- adiantamento salarial;
- adiantamento de 13º salário;
- aviso prévio não cumprido no pedido de demissão;
- vale-transporte proporcional;
- plano de saúde/coparticipação;
- empréstimo consignado;
- pensão alimentícia judicial;
- danos causados pelo empregado, quando houver previsão legal/contratual;
- outros descontos com autorização válida.

Validação:

```
Desconto não autorizado não deve ser lançado.
Desconto de dano exige dolo ou previsão contratual aplicável.
Desconto de aviso em pedido de demissão não pode superar 30 dias de salário.
```

## 9. Prazos e obrigações acessórias

### 9.1 Prazo de pagamento da rescisão

Regra geral:

```
Pagamento das verbas rescisórias = até 10 dias contados do término do contrato
```

Aplicar tanto para:

- aviso trabalhado;
- aviso indenizado;
- pedido de demissão;
- justa causa;
- acordo;
- término de contrato determinado.

Multa por atraso:

```
Se pagamento fora do prazo legal:
    Multa ao empregado = 1 salário do empregado
```

### 9.2 eSocial S-2299

Evento:

```
S-2299 - Desligamento
```

Campos relevantes para cálculo:

| Campo | Uso |
|---|---|
| mtvDeslig | Motivo do desligamento conforme Tabela 19 do eSocial |
| dtDeslig | Último dia trabalhado |
| dtAvPrv | Data de concessão do aviso prévio, quando houver |
| indPagtoAPI | Indica pagamento de aviso prévio indenizado |
| dtProjFimAPI | Data projetada do fim do aviso indenizado |
| verbasResc | Grupo de verbas rescisórias |
| dmDev | Demonstrativos de valores devidos |

Regra de prazo operacional:

```
Enviar S-2299 no prazo definido no Manual de Orientação do eSocial vigente.
Prazo operacional adotado: até 10 dias.
```

Validação:

```
O motivo do desligamento deve ser compatível com a categoria do trabalhador e com a Tabela 19 vigente.
```

### 9.3 eSocial S-2399

Para trabalhador sem vínculo de emprego informado por S-2300, como estagiário:

```
Usar S-2399 - Trabalhador Sem Vínculo de Emprego/Estatutário - Término
```

Não enviar verbas celetistas inexistentes para estagiário.

### 9.4 FGTS Digital

O FGTS rescisório deve ser apurado com base nas informações de remuneração e desligamento.

Gerar bases para:

- FGTS do mês da rescisão;
- FGTS sobre 13º proporcional;
- FGTS sobre aviso indenizado;
- multa rescisória;
- informação de saque, quando aplicável.

Regra:

```
FGTS não é desconto do empregado.
FGTS e multa devem aparecer como bases informativas/guia, não como desconto do líquido.
```

## 10. Cenários especiais

### 10.1 Férias em aberto

Separar:

- férias vencidas simples;
- férias vencidas em dobro;
- férias proporcionais;
- 1/3 sobre cada grupo.

Não misturar férias vencidas com férias proporcionais em uma rubrica única sem demonstrativo.

### 10.2 Aviso trabalhado

No aviso trabalhado:

```
O empregado trabalha durante o período de aviso.
Os dias trabalhados são remunerados como salário.
Há incidência normal de INSS, IRRF e FGTS.
```

Na dispensa sem justa causa com aviso trabalhado, o empregado tem direito à redução de jornada legal durante o aviso, sem prejuízo salarial.

Tratamento:

```
Controlar aviso trabalhado como período de folha normal até a data final.
Na rescisão, calcular saldo apenas do mês final.
```

### 10.3 Aviso indenizado

No aviso indenizado:

```
O empregado não trabalha o período.
O empregador paga o valor correspondente ao aviso.
O período projeta tempo de serviço para férias e 13º.
```

Incidências adotadas:

| Encargo | Incidência |
|---|:---:|
| INSS | Não |
| IRRF | Sim, conforme cadastro da rubrica |
| FGTS | Sim |

### 10.4 Afastamento por doença comum

Regra geral:

```
Dias 1 a 15 = pagos pela empresa
Dia 16 em diante = benefício previdenciário, se concedido
```

Impacto:

- dias pagos pela empresa integram saldo e encargos;
- período em benefício comum não gera salário pela empresa;
- para 13º, contar somente meses com pelo menos 15 dias pagos/trabalhados pela empresa;
- para férias, observar regra de perda do direito se benefício ultrapassar 6 meses no período aquisitivo.

### 10.5 Afastamento por acidente de trabalho

Impacto:

- estabilidade de 12 meses após retorno, quando preenchidos os requisitos legais;
- FGTS pode permanecer devido durante afastamento acidentário;
- período pode afetar férias se houver benefício por mais de 6 meses no período aquisitivo;
- rescisão sem justa causa durante estabilidade deve ser bloqueada ou indenizada conforme decisão jurídica.

### 10.6 Licença-maternidade

Impacto:

- conta como tempo de serviço;
- mantém avos de 13º;
- mantém direito a férias;
- FGTS é devido;
- dispensa sem justa causa durante estabilidade gestante deve ser bloqueada, salvo hipótese juridicamente válida.

### 10.7 PDV

Programa de Demissão Voluntária deve ser parametrizado.

Verbas normais:

```
Calcular conforme modalidade efetiva do desligamento.
```

Verba de incentivo:

```
Rubrica indenizatória própria, com incidências conforme instrumento do PDV e legislação aplicável.
```

### 10.8 Reintegração

Se houver reintegração posterior:

```
Não recalcular rescisão original como se nunca tivesse existido sem evento/ordem de retificação.
Gerar fluxo de retificação no eSocial e recomposição de bases.
```

## 11. Simulações completas

As simulações abaixo são reproduzíveis com os parâmetros da seção 2.2.

### 11.1 Caso 01 - Dispensa sem justa causa com aviso indenizado e IRRF

#### Dados de entrada

| Parâmetro | Valor |
|---|---:|
| Modalidade | Dispensa sem justa causa |
| Regime | Mensalista |
| Data de admissão | 01/01/2026 |
| Data de desligamento | 05/01/2026 |
| Salário mensal | R$ 8.000,0000 |
| Aviso prévio | Indenizado |
| Dias de aviso | 30 dias |
| Dependentes IRRF | 0 |
| Férias vencidas | Não |
| Adiantamento 13º | R$ 0,0000 |
| Saldo FGTS anterior | R$ 0,0000 |
| Alíquota FGTS | 8,0000% |

#### 11.1.1 Saldo de salário

```
Valor diário = R$ 8.000,0000 / 30
Valor diário = R$ 266,6667

Saldo de salário = R$ 266,6667 * 5
Saldo de salário = R$ 1.333,3333
```

Resultado:

```
R$ 1.333,33
```

Base legal: CLT, art. 457.

#### 11.1.2 Aviso prévio indenizado

```
Aviso indenizado = R$ 8.000,0000 / 30 * 30
Aviso indenizado = R$ 8.000,0000
```

Resultado:

```
R$ 8.000,00
```

Base legal: CLT, art. 487; Lei nº 12.506/2011.

#### 11.1.3 Avos de 13º

Projeção:

```
Data projetada = 05/01/2026 + 30 dias
Data projetada = 04/02/2026
```

Contagem:

```
Janeiro/2026 = 31 dias de vínculo considerando projeção -> conta 1 avo
Fevereiro/2026 = 4 dias de projeção -> não conta
Avos de 13º = 1
```

#### 11.1.4 13º proporcional

```
13º proporcional = R$ 8.000,0000 * 1 / 12
13º proporcional = R$ 666,6667
```

Resultado:

```
R$ 666,67
```

Base legal: Constituição Federal, art. 7º, VIII; Lei nº 4.090/1962.

#### 11.1.5 Férias proporcionais

```
Avos de férias = 1
Férias proporcionais = R$ 8.000,0000 * 1 / 12
Férias proporcionais = R$ 666,6667

1/3 constitucional = R$ 666,6667 / 3
1/3 constitucional = R$ 222,2222

Total férias proporcionais = R$ 666,6667 + R$ 222,2222
Total férias proporcionais = R$ 888,8889
```

Resultado:

```
R$ 888,89
```

Base legal: Constituição Federal, art. 7º, XVII; CLT, arts. 146 e 147.

#### 11.1.6 INSS

Base mensal:

```
Base INSS mensal = Saldo de salário
Base INSS mensal = R$ 1.333,3333

INSS mensal = R$ 1.333,3333 * 7,5000%
INSS mensal = R$ 100,0000
```

Base do 13º:

```
Base INSS 13º = R$ 666,6667
INSS 13º = R$ 666,6667 * 7,5000%
INSS 13º = R$ 50,0000
```

Resultado:

```
INSS mensal: R$ 100,00
INSS 13º:   R$  50,00
```

Base legal: Lei nº 8.212/1991.

#### 11.1.7 IRRF

Base mensal:

```
Verbas tributáveis mensais = Saldo + Aviso indenizado
Verbas tributáveis mensais = R$ 1.333,3333 + R$ 8.000,0000
Verbas tributáveis mensais = R$ 9.333,3333

Base IRRF mensal = R$ 9.333,3333 - R$ 100,0000
Base IRRF mensal = R$ 9.233,3333
```

Como a base está acima do limite de redução mensal usado na simulação, a redução é zero.

```
IRRF mensal = R$ 9.233,3333 * 27,5000% - R$ 908,73
IRRF mensal = R$ 2.539,1667 - R$ 908,73
IRRF mensal = R$ 1.630,4367
```

Base do 13º:

```
Base IRRF 13º = R$ 666,6667 - R$ 50,0000
Base IRRF 13º = R$ 616,6667
```

Como a base do 13º está na faixa de isenção:

```
IRRF 13º = R$ 0,00
```

Resultado:

```
IRRF mensal: R$ 1.630,44
IRRF 13º:   R$     0,00
```

Base legal: Decreto nº 9.580/2018; Receita Federal, tabela vigente.

#### 11.1.8 FGTS e multa

```
Base FGTS = Saldo + Aviso indenizado + 13º proporcional
Base FGTS = R$ 1.333,3333 + R$ 8.000,0000 + R$ 666,6667
Base FGTS = R$ 10.000,0000

FGTS rescisório = R$ 10.000,0000 * 8,0000%
FGTS rescisório = R$ 800,0000

Base multa FGTS = Saldo FGTS anterior + FGTS rescisório
Base multa FGTS = R$ 0,0000 + R$ 800,0000
Base multa FGTS = R$ 800,0000

Multa FGTS 40% = R$ 800,0000 * 40,0000%
Multa FGTS 40% = R$ 320,0000
```

Resultado:

```
FGTS rescisório: R$ 800,00
Multa FGTS 40%: R$ 320,00
Total guia FGTS: R$ 1.120,00
```

Base legal: Lei nº 8.036/1990.

#### 11.1.9 Resultado final

```
(+) Saldo de salário:               R$  1.333,33
(+) Aviso prévio indenizado:        R$  8.000,00
(+) 13º proporcional:               R$    666,67
(+) Férias proporcionais + 1/3:     R$    888,89
(=) Total bruto em folha:           R$ 10.888,89

(-) INSS mensal:                    R$    100,00
(-) INSS 13º:                       R$     50,00
(-) IRRF mensal:                    R$  1.630,44
(-) IRRF 13º:                       R$      0,00
(=) Líquido em folha:               R$  9.108,45

Base FGTS rescisório:               R$ 10.000,00
FGTS rescisório:                    R$    800,00
Multa FGTS 40%:                     R$    320,00
Total guia FGTS:                    R$  1.120,00
```

### 11.2 Caso 02 - Pedido de demissão sem cumprimento do aviso

#### Dados de entrada

| Parâmetro | Valor |
|---|---:|
| Modalidade | Pedido de demissão |
| Regime | Mensalista |
| Data de admissão | 01/03/2026 |
| Data de desligamento | 10/07/2026 |
| Salário mensal | R$ 3.000,0000 |
| Aviso prévio | Não cumprido |
| Dias de aviso descontados | 30 dias |
| Dependentes IRRF | 0 |
| Férias vencidas | Não |
| Adiantamento 13º | R$ 0,0000 |
| Alíquota FGTS | 8,0000% |

#### 11.2.1 Saldo de salário

```
Valor diário = R$ 3.000,0000 / 30
Valor diário = R$ 100,0000

Saldo de salário = R$ 100,0000 * 10
Saldo de salário = R$ 1.000,0000
```

Resultado:

```
R$ 1.000,00
```

#### 11.2.2 13º proporcional

Contagem:

```
Março = conta
Abril = conta
Maio = conta
Junho = conta
Julho = 10 dias -> não conta
Avos = 4
```

```
13º proporcional = R$ 3.000,0000 * 4 / 12
13º proporcional = R$ 1.000,0000
```

Resultado:

```
R$ 1.000,00
```

#### 11.2.3 Férias proporcionais

```
Férias proporcionais = R$ 3.000,0000 * 4 / 12
Férias proporcionais = R$ 1.000,0000

1/3 constitucional = R$ 1.000,0000 / 3
1/3 constitucional = R$ 333,3333

Total férias proporcionais = R$ 1.333,3333
```

Resultado:

```
R$ 1.333,33
```

#### 11.2.4 Desconto de aviso não cumprido

```
Desconto aviso = R$ 3.000,0000 / 30 * 30
Desconto aviso = R$ 3.000,0000
```

Resultado:

```
R$ 3.000,00
```

Validação:

```
O desconto está limitado a 30 dias de salário.
```

#### 11.2.5 INSS e IRRF

INSS mensal:

```
Base INSS mensal = R$ 1.000,0000
INSS mensal = R$ 1.000,0000 * 7,5000%
INSS mensal = R$ 75,0000
```

INSS 13º:

```
Base INSS 13º = R$ 1.000,0000
INSS 13º = R$ 1.000,0000 * 7,5000%
INSS 13º = R$ 75,0000
```

IRRF:

```
Base IRRF mensal = R$ 1.000,0000 - R$ 75,0000
Base IRRF mensal = R$ 925,0000
IRRF mensal = R$ 0,00

Base IRRF 13º = R$ 1.000,0000 - R$ 75,0000
Base IRRF 13º = R$ 925,0000
IRRF 13º = R$ 0,00
```

#### 11.2.6 FGTS

```
Base FGTS = Saldo + 13º proporcional
Base FGTS = R$ 1.000,0000 + R$ 1.000,0000
Base FGTS = R$ 2.000,0000

FGTS rescisório = R$ 2.000,0000 * 8,0000%
FGTS rescisório = R$ 160,0000
```

Não há multa FGTS.

#### 11.2.7 Resultado final

```
(+) Saldo de salário:               R$ 1.000,00
(+) 13º proporcional:               R$ 1.000,00
(+) Férias proporcionais + 1/3:     R$ 1.333,33
(=) Total bruto:                    R$ 3.333,33

(-) INSS mensal:                    R$    75,00
(-) INSS 13º:                       R$    75,00
(-) Aviso não cumprido:             R$ 3.000,00
(-) IRRF mensal:                    R$     0,00
(-) IRRF 13º:                       R$     0,00
(=) Líquido em folha:               R$   183,33

Base FGTS:                          R$ 2.000,00
FGTS rescisório:                    R$   160,00
Multa FGTS:                         R$     0,00
```

### 11.3 Caso 03 - Justa causa com múltiplos períodos de férias

#### Dados de entrada

| Parâmetro | Valor |
|---|---:|
| Modalidade | Dispensa com justa causa |
| Regime | Mensalista |
| Data de admissão | 01/01/2024 |
| Data de desligamento | 12/03/2026 |
| Salário mensal | R$ 3.600,0000 |
| Férias PA 2024 | Não gozadas, concessivo vencido |
| Férias PA 2025 | Não gozadas, concessivo em aberto |
| Férias proporcionais 2026 | Não devidas por justa causa |
| 13º proporcional | Não devido por justa causa |
| Dependentes IRRF | 0 |
| Alíquota FGTS | 8,0000% |

#### 11.3.1 Saldo de salário

```
Valor diário = R$ 3.600,0000 / 30
Valor diário = R$ 120,0000

Saldo de salário = R$ 120,0000 * 12
Saldo de salário = R$ 1.440,0000
```

Resultado:

```
R$ 1.440,00
```

#### 11.3.2 Férias vencidas em dobro - PA 2024

```
Férias em dobro = R$ 3.600,0000 * 2
Férias em dobro = R$ 7.200,0000

1/3 constitucional = R$ 7.200,0000 / 3
1/3 constitucional = R$ 2.400,0000

Total PA 2024 = R$ 7.200,0000 + R$ 2.400,0000
Total PA 2024 = R$ 9.600,0000
```

Resultado:

```
R$ 9.600,00
```

#### 11.3.3 Férias vencidas simples - PA 2025

```
Férias simples = R$ 3.600,0000
1/3 constitucional = R$ 3.600,0000 / 3
1/3 constitucional = R$ 1.200,0000

Total PA 2025 = R$ 3.600,0000 + R$ 1.200,0000
Total PA 2025 = R$ 4.800,0000
```

Resultado:

```
R$ 4.800,00
```

#### 11.3.4 Verbas não devidas

```
Aviso prévio = R$ 0,00
13º proporcional = R$ 0,00
Férias proporcionais = R$ 0,00
Multa FGTS = R$ 0,00
```

#### 11.3.5 INSS, IRRF e FGTS

INSS:

```
Base INSS mensal = Saldo de salário
Base INSS mensal = R$ 1.440,0000

INSS mensal = R$ 1.440,0000 * 7,5000%
INSS mensal = R$ 108,0000
```

IRRF:

```
Base IRRF mensal = R$ 1.440,0000 - R$ 108,0000
Base IRRF mensal = R$ 1.332,0000
IRRF mensal = R$ 0,00
```

FGTS:

```
Base FGTS = R$ 1.440,0000
FGTS = R$ 1.440,0000 * 8,0000%
FGTS = R$ 115,2000
```

#### 11.3.6 Resultado final

```
(+) Saldo de salário:               R$  1.440,00
(+) Férias PA 2024 em dobro + 1/3: R$  9.600,00
(+) Férias PA 2025 simples + 1/3:  R$  4.800,00
(=) Total bruto:                    R$ 15.840,00

(-) INSS mensal:                    R$    108,00
(-) IRRF mensal:                    R$      0,00
(=) Líquido em folha:               R$ 15.732,00

Base FGTS:                          R$  1.440,00
FGTS rescisório:                    R$    115,20
Multa FGTS:                         R$      0,00
```

### 11.4 Caso 04 - Acordo entre empregado e empregador

#### Dados de entrada

| Parâmetro | Valor |
|---|---:|
| Modalidade | Acordo CLT art. 484-A |
| Regime | Mensalista |
| Data de admissão | 01/07/2024 |
| Data de desligamento | 10/07/2026 |
| Salário mensal | R$ 2.400,0000 |
| Aviso prévio | Indenizado pela metade |
| Anos completos | 2 |
| Dias de aviso integral | 36 dias |
| Dependentes IRRF | 0 |
| Férias vencidas | Não |
| Saldo FGTS anterior | R$ 6.000,0000 |
| Alíquota FGTS | 8,0000% |

#### 11.4.1 Saldo de salário

```
Valor diário = R$ 2.400,0000 / 30
Valor diário = R$ 80,0000

Saldo de salário = R$ 80,0000 * 10
Saldo de salário = R$ 800,0000
```

Resultado:

```
R$ 800,00
```

#### 11.4.2 Aviso indenizado pela metade

Aviso integral:

```
Aviso integral = R$ 2.400,0000 / 30 * 36
Aviso integral = R$ 2.880,0000
```

Acordo:

```
Aviso devido = R$ 2.880,0000 * 50,0000%
Aviso devido = R$ 1.440,0000
```

Resultado:

```
R$ 1.440,00
```

#### 11.4.3 Avos de 13º

Projeção:

```
Data projetada = 10/07/2026 + 36 dias
Data projetada = 15/08/2026
```

Contagem:

```
Janeiro a junho = 6 avos
Julho = 31 dias considerando projeção -> conta
Agosto = 15 dias de projeção -> conta
Avos totais = 8
```

```
13º proporcional = R$ 2.400,0000 * 8 / 12
13º proporcional = R$ 1.600,0000
```

Resultado:

```
R$ 1.600,00
```

#### 11.4.4 Férias proporcionais

Premissa:

```
Período aquisitivo anterior já gozado.
Período atual iniciou em 01/07/2026.
```

Contagem:

```
Julho = conta
Agosto = conta pela projeção de 15 dias
Avos de férias = 2
```

```
Férias proporcionais = R$ 2.400,0000 * 2 / 12
Férias proporcionais = R$ 400,0000

1/3 constitucional = R$ 400,0000 / 3
1/3 constitucional = R$ 133,3333

Total férias proporcionais = R$ 533,3333
```

Resultado:

```
R$ 533,33
```

#### 11.4.5 INSS e IRRF

INSS mensal:

```
Base INSS mensal = R$ 800,0000
INSS mensal = R$ 800,0000 * 7,5000%
INSS mensal = R$ 60,0000
```

INSS 13º:

```
Base INSS 13º = R$ 1.600,0000
INSS 13º = R$ 1.600,0000 * 7,5000%
INSS 13º = R$ 120,0000
```

IRRF mensal:

```
Base IRRF mensal = R$ 800,0000 + R$ 1.440,0000 - R$ 60,0000
Base IRRF mensal = R$ 2.180,0000
IRRF mensal = R$ 0,00
```

IRRF 13º:

```
Base IRRF 13º = R$ 1.600,0000 - R$ 120,0000
Base IRRF 13º = R$ 1.480,0000
IRRF 13º = R$ 0,00
```

#### 11.4.6 FGTS e multa de 20%

```
Base FGTS = Saldo + Aviso indenizado + 13º proporcional
Base FGTS = R$ 800,0000 + R$ 1.440,0000 + R$ 1.600,0000
Base FGTS = R$ 3.840,0000

FGTS rescisório = R$ 3.840,0000 * 8,0000%
FGTS rescisório = R$ 307,2000

Base multa FGTS = R$ 6.000,0000 + R$ 307,2000
Base multa FGTS = R$ 6.307,2000

Multa FGTS 20% = R$ 6.307,2000 * 20,0000%
Multa FGTS 20% = R$ 1.261,4400

Saque permitido = R$ 6.307,2000 * 80,0000%
Saque permitido = R$ 5.045,7600
```

Resultado:

```
FGTS rescisório: R$   307,20
Multa FGTS 20%: R$ 1.261,44
Saque até 80%:  R$ 5.045,76
```

#### 11.4.7 Resultado final

```
(+) Saldo de salário:               R$   800,00
(+) Aviso indenizado 50%:           R$ 1.440,00
(+) 13º proporcional:               R$ 1.600,00
(+) Férias proporcionais + 1/3:     R$   533,33
(=) Total bruto em folha:           R$ 4.373,33

(-) INSS mensal:                    R$    60,00
(-) INSS 13º:                       R$   120,00
(-) IRRF mensal:                    R$     0,00
(-) IRRF 13º:                       R$     0,00
(=) Líquido em folha:               R$ 4.193,33

Base FGTS:                          R$ 3.840,00
FGTS rescisório:                    R$   307,20
Multa FGTS 20%:                     R$ 1.261,44
Saque permitido do FGTS:            R$ 5.045,76
Seguro-desemprego:                  Não devido
```

### 11.5 Caso 05 - Término normal de contrato de experiência

#### Dados de entrada

| Parâmetro | Valor |
|---|---:|
| Modalidade | Término normal de contrato de experiência |
| Regime | Mensalista com jornada parcial |
| Data de admissão | 01/05/2026 |
| Data final do contrato | 29/07/2026 |
| Data de desligamento | 29/07/2026 |
| Salário mensal proporcional | R$ 1.500,0000 |
| Aviso prévio | Não devido |
| Dependentes IRRF | 0 |
| Férias vencidas | Não |
| Alíquota FGTS | 8,0000% |

#### 11.5.1 Saldo de salário

```
Valor diário = R$ 1.500,0000 / 30
Valor diário = R$ 50,0000

Saldo de salário = R$ 50,0000 * 29
Saldo de salário = R$ 1.450,0000
```

Resultado:

```
R$ 1.450,00
```

#### 11.5.2 13º proporcional

```
Maio = conta
Junho = conta
Julho = conta
Avos = 3

13º proporcional = R$ 1.500,0000 * 3 / 12
13º proporcional = R$ 375,0000
```

Resultado:

```
R$ 375,00
```

#### 11.5.3 Férias proporcionais

```
Férias proporcionais = R$ 1.500,0000 * 3 / 12
Férias proporcionais = R$ 375,0000

1/3 constitucional = R$ 375,0000 / 3
1/3 constitucional = R$ 125,0000

Total férias proporcionais = R$ 500,0000
```

Resultado:

```
R$ 500,00
```

#### 11.5.4 INSS, IRRF e FGTS

INSS mensal:

```
Base INSS mensal = R$ 1.450,0000
INSS mensal = R$ 1.450,0000 * 7,5000%
INSS mensal = R$ 108,7500
```

INSS 13º:

```
Base INSS 13º = R$ 375,0000
INSS 13º = R$ 375,0000 * 7,5000%
INSS 13º = R$ 28,1250
```

IRRF:

```
Base IRRF mensal = R$ 1.450,0000 - R$ 108,7500
Base IRRF mensal = R$ 1.341,2500
IRRF mensal = R$ 0,00

Base IRRF 13º = R$ 375,0000 - R$ 28,1250
Base IRRF 13º = R$ 346,8750
IRRF 13º = R$ 0,00
```

FGTS:

```
Base FGTS = R$ 1.450,0000 + R$ 375,0000
Base FGTS = R$ 1.825,0000

FGTS rescisório = R$ 1.825,0000 * 8,0000%
FGTS rescisório = R$ 146,0000
```

#### 11.5.5 Resultado final

```
(+) Saldo de salário:               R$ 1.450,00
(+) 13º proporcional:               R$   375,00
(+) Férias proporcionais + 1/3:     R$   500,00
(=) Total bruto:                    R$ 2.325,00

(-) INSS mensal:                    R$   108,75
(-) INSS 13º:                       R$    28,13
(-) IRRF mensal:                    R$     0,00
(-) IRRF 13º:                       R$     0,00
(=) Líquido em folha:               R$ 2.188,12

Base FGTS:                          R$ 1.825,00
FGTS rescisório:                    R$   146,00
Multa FGTS:                         R$     0,00
Aviso prévio:                       R$     0,00
```

### 11.6 Caso 06 - Rescisão antecipada de contrato determinado pelo empregador

#### Dados de entrada

| Parâmetro | Valor |
|---|---:|
| Modalidade | Rescisão antecipada pelo empregador |
| Tipo de contrato | Prazo determinado sem cláusula assecuratória |
| Prazo total | 180 dias |
| Data de admissão | 01/01/2026 |
| Data de desligamento antecipado | 16/04/2026 |
| Dias restantes até o termo final | 74 dias |
| Salário mensal | R$ 3.000,0000 |
| Férias vencidas | Não |
| Dependentes IRRF | 0 |
| Saldo FGTS anterior | R$ 1.500,0000 |
| Alíquota FGTS | 8,0000% |

#### 11.6.1 Saldo de salário

```
Valor diário = R$ 3.000,0000 / 30
Valor diário = R$ 100,0000

Saldo de salário = R$ 100,0000 * 16
Saldo de salário = R$ 1.600,0000
```

Resultado:

```
R$ 1.600,00
```

#### 11.6.2 13º proporcional

```
Janeiro = conta
Fevereiro = conta
Março = conta
Abril = 16 dias -> conta
Avos = 4

13º proporcional = R$ 3.000,0000 * 4 / 12
13º proporcional = R$ 1.000,0000
```

Resultado:

```
R$ 1.000,00
```

#### 11.6.3 Férias proporcionais

```
Férias proporcionais = R$ 3.000,0000 * 4 / 12
Férias proporcionais = R$ 1.000,0000

1/3 constitucional = R$ 1.000,0000 / 3
1/3 constitucional = R$ 333,3333

Total férias proporcionais = R$ 1.333,3333
```

Resultado:

```
R$ 1.333,33
```

#### 11.6.4 Indenização do art. 479 da CLT

```
Remuneração restante = R$ 100,0000 * 74
Remuneração restante = R$ 7.400,0000

Indenização art. 479 = R$ 7.400,0000 * 50,0000%
Indenização art. 479 = R$ 3.700,0000
```

Resultado:

```
R$ 3.700,00
```

#### 11.6.5 INSS, IRRF e FGTS

INSS mensal:

```
Base INSS mensal = R$ 1.600,0000
INSS mensal = R$ 1.600,0000 * 7,5000%
INSS mensal = R$ 120,0000
```

INSS 13º:

```
Base INSS 13º = R$ 1.000,0000
INSS 13º = R$ 1.000,0000 * 7,5000%
INSS 13º = R$ 75,0000
```

IRRF:

```
Base IRRF mensal = R$ 1.600,0000 - R$ 120,0000
Base IRRF mensal = R$ 1.480,0000
IRRF mensal = R$ 0,00

Base IRRF 13º = R$ 1.000,0000 - R$ 75,0000
Base IRRF 13º = R$ 925,0000
IRRF 13º = R$ 0,00
```

FGTS:

```
Base FGTS = R$ 1.600,0000 + R$ 1.000,0000
Base FGTS = R$ 2.600,0000

FGTS rescisório = R$ 2.600,0000 * 8,0000%
FGTS rescisório = R$ 208,0000

Base multa FGTS = R$ 1.500,0000 + R$ 208,0000
Base multa FGTS = R$ 1.708,0000

Multa FGTS 40% = R$ 1.708,0000 * 40,0000%
Multa FGTS 40% = R$ 683,2000
```

#### 11.6.6 Resultado final

```
(+) Saldo de salário:               R$ 1.600,00
(+) 13º proporcional:               R$ 1.000,00
(+) Férias proporcionais + 1/3:     R$ 1.333,33
(+) Indenização art. 479 CLT:       R$ 3.700,00
(=) Total bruto em folha:           R$ 7.633,33

(-) INSS mensal:                    R$   120,00
(-) INSS 13º:                       R$    75,00
(-) IRRF mensal:                    R$     0,00
(-) IRRF 13º:                       R$     0,00
(=) Líquido em folha:               R$ 7.438,33

Base FGTS:                          R$ 2.600,00
FGTS rescisório:                    R$   208,00
Multa FGTS 40%:                     R$   683,20
Total guia FGTS:                    R$   891,20
```

### 11.7 Caso 07 - Encerramento de estágio

#### Dados de entrada

| Parâmetro | Valor |
|---|---:|
| Modalidade | Encerramento de estágio |
| Data de início | 01/01/2026 |
| Data de encerramento | 12/04/2026 |
| Bolsa mensal | R$ 1.200,0000 |
| Meses para recesso proporcional | 4 |
| Auxílio-transporte pendente | R$ 0,0000 |
| Descontos autorizados | R$ 0,0000 |

#### 11.7.1 Saldo de bolsa

```
Valor diário = R$ 1.200,0000 / 30
Valor diário = R$ 40,0000

Saldo de bolsa = R$ 40,0000 * 12
Saldo de bolsa = R$ 480,0000
```

Resultado:

```
R$ 480,00
```

#### 11.7.2 Recesso remunerado proporcional

```
Recesso proporcional = R$ 1.200,0000 * 4 / 12
Recesso proporcional = R$ 400,0000
```

Resultado:

```
R$ 400,00
```

#### 11.7.3 Encargos

Como estágio regular não é vínculo de emprego:

```
INSS empregado = R$ 0,00
FGTS = R$ 0,00
13º salário = R$ 0,00
Aviso prévio = R$ 0,00
Multa FGTS = R$ 0,00
```

IRRF:

```
Base IRRF = R$ 480,0000 + R$ 400,0000
Base IRRF = R$ 880,0000
IRRF = R$ 0,00
```

#### 11.7.4 Resultado final

```
(+) Saldo de bolsa:                 R$ 480,00
(+) Recesso proporcional:           R$ 400,00
(=) Total bruto:                    R$ 880,00

(-) INSS:                           R$   0,00
(-) IRRF:                           R$   0,00
(-) FGTS:                           R$   0,00
(=) Líquido a pagar:                R$ 880,00
```

## 12. Checklist de validação antes de fechar a rescisão

Antes de concluir o cálculo, validar:

- [ ] Motivo de desligamento compatível com o contrato.
- [ ] Data de desligamento correta.
- [ ] Aviso prévio trabalhado, indenizado, dispensado ou descontado.
- [ ] Projeção do aviso aplicada aos avos quando devida.
- [ ] Avos de 13º calculados mês a mês.
- [ ] Avos de férias calculados por período aquisitivo.
- [ ] Férias vencidas simples separadas de férias em dobro.
- [ ] Férias proporcionais removidas em justa causa.
- [ ] 13º proporcional removido em justa causa.
- [ ] Art. 479 aplicado somente a prazo determinado sem cláusula assecuratória.
- [ ] Art. 480 aplicado somente com prejuízo informado.
- [ ] Estabilidades verificadas.
- [ ] Afastamentos considerados.
- [ ] INSS mensal separado do INSS do 13º.
- [ ] IRRF mensal separado do IRRF do 13º.
- [ ] FGTS calculado somente sobre verbas incidentes.
- [ ] Multa FGTS calculada sobre saldo correto.
- [ ] Descontos autorizados conferidos.
- [ ] Líquido não inclui FGTS como desconto.
- [ ] Rubricas possuem incidências parametrizadas.
- [ ] eSocial S-2299 ou S-2399 compatível com o caso.
- [ ] Prazo legal de pagamento respeitado.

## 13. Fontes oficiais de referência

- Constituição Federal: https://www.planalto.gov.br/ccivil_03/constituicao/constituicao.htm
- CLT: https://www.planalto.gov.br/ccivil_03/decreto-lei/del5452.htm
- Lei nº 605/1949: https://www.planalto.gov.br/ccivil_03/leis/l0605.htm
- Lei nº 4.090/1962: https://www.planalto.gov.br/ccivil_03/leis/l4090.htm
- Lei nº 4.749/1965: https://www.planalto.gov.br/ccivil_03/leis/l4749.htm
- Lei nº 7.998/1990: https://www.planalto.gov.br/ccivil_03/leis/l7998.htm
- Lei nº 8.036/1990: https://www.planalto.gov.br/ccivil_03/leis/l8036consol.htm
- Lei nº 8.212/1991: https://www.planalto.gov.br/ccivil_03/leis/l8212cons.htm
- Lei nº 8.213/1991: https://www.planalto.gov.br/ccivil_03/leis/l8213cons.htm
- Lei nº 11.788/2008: https://www.planalto.gov.br/ccivil_03/_ato2007-2010/2008/lei/l11788.htm
- Lei nº 12.506/2011: https://www.planalto.gov.br/ccivil_03/_ato2011-2014/2011/lei/l12506.htm
- Lei Complementar nº 150/2015: https://www.planalto.gov.br/ccivil_03/leis/lcp/lcp150.htm
- Decreto nº 9.579/2018: https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/decreto/d9579.htm
- Decreto nº 9.580/2018: https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/decreto/d9580.htm
- Receita Federal, tabelas do IRPF/IRRF: https://www.gov.br/receitafederal/pt-br/assuntos/meu-imposto-de-renda/tabelas
- eSocial, documentação técnica: https://www.gov.br/esocial/pt-br/documentacao-tecnica
- FGTS Digital: https://www.gov.br/trabalho-e-emprego/pt-br/servicos/empregador/fgtsdigital
- Caixa Econômica Federal, FGTS: https://www.caixa.gov.br/beneficios-trabalhador/fgts
