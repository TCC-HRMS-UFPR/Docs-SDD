# SIMULAÇÃO CÁLCULO DE RESCISÃO DE CONTRATO DE TRABALHO

## 1. Escopo

Este documento define a simulação de rescisão de contrato de trabalho CLT para o escopo inicial do sistema.

O objetivo é calcular uma memória rescisória simples, auditável e juridicamente coerente, reaproveitando dados já existentes de contrato, férias, folha, rubricas, jornada e parâmetros legais.

Não pertencem a este fluxo inicial:

- encerramento de estágio;
- rescisão indireta;
- culpa recíproca;
- força maior;
- falecimento do empregado;
- PDV;
- reintegração;
- trabalho intermitente;
- envio oficial ao eSocial, FGTS Digital ou CAIXA.

Esses cenários não são inválidos juridicamente. Eles apenas exigem regras, documentos ou decisões externas suficientes para justificar modelagem própria.

## 2. Dados de entrada

O RH deve informar o mínimo necessário:

| Grupo | Informado pelo RH | Obtido pelo sistema |
|---|---|---|
| Contrato | Motivo, datas, aviso | Admissão, tipo de contrato, salário, jornada, categoria e status |
| Férias | Nenhum dado manual, salvo ajuste justificado | Períodos aquisitivos, gozos, faltas e saldo |
| 13º | Nenhum dado manual, salvo ajuste justificado | Avos já acumulados, adiantamentos e médias |
| Jornada/Folha | Nenhum dado manual, salvo ajuste justificado | Eventos do mês, faltas, atrasos, médias e folhas fechadas |
| Encargos | Nenhum valor manual | Tabelas de INSS/IRRF, FGTS, salário mínimo, piso e CCT por competência |
| FGTS | Base ou saldo quando não integrado | Base histórica, depósitos rescisórios e multa |

Validações impeditivas:

```text
Contrato deve estar ativo.
Data de desligamento deve ser igual ou posterior à admissão.
Motivo deve ser compatível com o tipo de contrato.
Parâmetros legais da competência devem existir.
Eventos de jornada necessários ao saldo salarial devem estar consolidados.
Períodos de férias não podem estar sobrepostos ou inconsistentes.
Descontos não legais precisam de autorização válida.
```

## 3. Datas do domínio

As datas abaixo não devem ser fundidas:

```text
dataAvisoPrevio       = data da comunicação do aviso, quando houver
dataUltimoDiaTrabalho = último dia de prestação de serviço ou comparecimento
dataDesligamento      = término jurídico do contrato
dataProjetadaAviso    = fim projetado da parcela indenizada do aviso, se houver
```

Regras:

- `dataDesligamento` é a data usada como término do vínculo e não deve ser substituída pela projeção do aviso indenizado.
- `dataProjetadaAviso` serve para reflexos legais, como tempo de serviço, férias proporcionais e 13º proporcional.
- No aviso trabalhado, o término do contrato ocorre ao fim do aviso trabalhado.
- No aviso misto, a projeção considera somente a parcela indenizada.

## 4. Modalidades suportadas

| Modalidade | Aviso | 13º prop. | Férias vencidas | Férias prop. | Multa FGTS | Saque FGTS | Seguro-desemprego |
|---|---|---:|---:|---:|---:|---:|---:|
| Dispensa sem justa causa | Sim | Sim | Sim | Sim | 40% | Sim | Condicional |
| Pedido de demissão | Desconto até 30 dias se não cumprido | Sim | Sim | Sim | Não | Não | Não |
| Dispensa com justa causa | Não | Não | Sim | Não | Não | Não | Não |
| Acordo entre as partes (CLT, art. 484-A) | 50% se indenizado | Sim | Sim | Sim | 20% | Até 80% | Não |
| Término normal de contrato determinado/experiência | Não | Sim | Sim | Sim | Não | Sim | Não automático |
| Antecipação pelo empregador em contrato determinado sem cláusula assecuratória | Não | Sim | Sim | Sim | 40% | Sim | Condicional |
| Antecipação pelo empregado em contrato determinado sem cláusula assecuratória | Não | Sim | Sim | Sim | Não | Não | Não |

Se o contrato por prazo determinado tiver cláusula assecuratória do direito recíproco de rescisão antecipada, aplicar as regras de contrato por prazo indeterminado.

## 5. Regras por modalidade

### 5.1 Dispensa sem justa causa

Verbas devidas:

- saldo de salário;
- aviso prévio trabalhado, indenizado ou misto;
- 13º proporcional;
- férias vencidas, se houver;
- férias proporcionais;
- 1/3 constitucional sobre férias;
- FGTS do mês, do 13º e do aviso indenizado quando aplicável;
- multa de 40% do FGTS.

O seguro-desemprego não é calculado pelo sistema; o sistema apenas informa a elegibilidade como condicional, pois depende de requisitos legais e histórico externo.

### 5.2 Pedido de demissão

Verbas devidas:

- saldo de salário;
- 13º proporcional;
- férias vencidas, se houver;
- férias proporcionais;
- 1/3 constitucional.

Aviso:

```text
Se cumprido: não há desconto.
Se dispensado pelo empregador: não há desconto.
Se não cumprido e não dispensado: descontar até 30 dias de remuneração.
```

Não aplicar aviso proporcional de até 90 dias contra o empregado.

### 5.3 Dispensa com justa causa

Verbas devidas:

- saldo de salário;
- férias já adquiridas e não gozadas;
- 1/3 constitucional sobre férias adquiridas.

Férias adquiridas:

```text
Período aquisitivo completo e concessivo em aberto = férias simples + 1/3.
Período aquisitivo completo e concessivo vencido = férias em dobro + 1/3.
```

Não pagar:

- aviso prévio;
- 13º proporcional;
- férias proporcionais;
- multa do FGTS;
- saque do FGTS por motivo rescisório;
- seguro-desemprego.

### 5.4 Acordo entre as partes (CLT, art. 484-A)

Base legal: CLT, art. 484-A.

Verbas:

- metade do aviso prévio, se indenizado;
- multa de 20% do FGTS;
- demais verbas trabalhistas integrais;
- saque do FGTS limitado a até 80%;
- sem seguro-desemprego.

Regra de simplificação:

```text
Valor do aviso no acordo = valor integral do aviso indenizado * 50%
Dias projetados = dias indenizados efetivamente pagos no acordo
```

Assim, a projeção do acordo acompanha a parcela de aviso indenizado efetivamente devida, sem criar uma modalidade paralela de cálculo.

### 5.5 Contrato determinado ou experiência

Contrato de experiência e contrato de aprendizagem são contratos por prazo determinado, mas aprendizagem possui características próprias do contrato e da folha. No escopo de Rescisão, "aprendiz" não deve ser motivo de rescisão separado; o motor deve usar o tipo do contrato para aplicar FGTS de 2% e demais regras já existentes no cálculo de folha de aprendiz.

No término normal:

- saldo de salário;
- 13º proporcional;
- férias proporcionais;
- férias vencidas, se houver;
- 1/3 constitucional;
- FGTS do mês e do 13º;
- saque do FGTS por extinção normal de contrato a termo;
- sem aviso prévio;
- sem multa de 40%.

Na antecipação pelo empregador sem cláusula assecuratória:

```text
Indenização art. 479 = 50% da remuneração que seria devida até o fim previsto do contrato
```

Na antecipação pelo empregado sem cláusula assecuratória:

```text
Desconto art. 480 = prejuízo comprovado causado ao empregador
Limite individual = valor que seria devido ao empregado pelo art. 479
```

As compensações do empregador no pagamento rescisório também devem respeitar o limite de uma remuneração mensal previsto no art. 477, § 5º, da CLT.

## 6. Ordem do cálculo

```text
1. Validar contrato, motivo, datas e parâmetros.
2. Definir data de desligamento, último dia trabalhado e projeção do aviso.
3. Calcular aviso prévio aplicável.
4. Calcular saldo de salário e verbas variáveis do período.
5. Calcular avos de 13º.
6. Calcular férias vencidas, em dobro e proporcionais.
7. Calcular indenizações de contrato determinado, quando houver.
8. Formar bases de INSS, IRRF e FGTS por rubrica.
9. Calcular INSS e IRRF.
10. Calcular FGTS rescisório e multa.
11. Aplicar descontos autorizados.
12. Apurar total bruto, descontos, líquido e bases informativas.
```

Não calcular encargos antes de fechar todas as verbas que compõem suas bases.

## 7. Fórmulas essenciais

### 7.1 Aviso prévio proporcional

```text
Dias de aviso = 30 + (anos completos de serviço * 3)
Limite máximo = 90 dias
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

No aviso concedido pelo empregador:

```text
Dias trabalhados = mínimo(dias de aviso, 30)
Dias indenizados = dias de aviso - dias trabalhados
```

Se o aviso for totalmente indenizado:

```text
Dias trabalhados = 0
Dias indenizados = dias de aviso
```

### 7.2 Saldo de salário mensalista

```text
Valor diário = remuneração mensal / 30
Saldo de salário = valor diário * dias remuneráveis até a data de desligamento
```

Para horistas, aprendizes ou jornada variável, reaproveitar a metodologia do motor de folha correspondente.

### 7.3 13º proporcional

```text
Avos de 13º = meses do ano com 15 dias ou mais de trabalho
13º proporcional = base do 13º * avos / 12
13º líquido = 13º proporcional - adiantamentos - INSS 13º - IRRF 13º
```

Quando houver aviso indenizado, a projeção conta para avos se completar 15 dias em uma competência.

### 7.4 Férias vencidas e proporcionais

Férias vencidas:

```text
Férias simples = base de férias * dias de direito / 30
1/3 constitucional = férias simples / 3
```

Férias em dobro:

```text
Férias em dobro = base de férias * 2
1/3 constitucional = férias em dobro / 3
```

Férias proporcionais:

```text
Avos de férias = meses do período aquisitivo com 15 dias ou mais
Férias proporcionais = base de férias * avos / 12
1/3 constitucional = férias proporcionais / 3
```

Na justa causa, não pagar férias proporcionais.

### 7.5 FGTS e multa

```text
FGTS rescisório = soma das bases de FGTS * alíquota aplicável
Multa 40% = base histórica de FGTS para fins rescisórios * 40%
Multa 20% = base histórica de FGTS para fins rescisórios * 20%
```

A base histórica deve incluir os depósitos devidos durante o contrato e os depósitos rescisórios ainda não considerados, conforme retorno do FGTS Digital/CAIXA ou base validada.

FGTS e multa não entram como desconto do líquido da rescisão. São valores informativos, recolhidos ou movimentados fora do pagamento líquido ao empregado.

## 8. Incidências principais

| Verba | INSS | IRRF | FGTS |
|---|:---:|:---:|:---:|
| Saldo de salário | Sim | Sim | Sim |
| Aviso trabalhado | Sim | Sim | Sim |
| Aviso indenizado | Não | Não | Sim |
| 13º proporcional | Sim, base separada | Sim, tributação exclusiva | Sim |
| 13º relativo ao aviso indenizado | Sim, em rubrica própria | Não, conforme rubrica própria do eSocial | Sim |
| Férias indenizadas simples, proporcionais ou em dobro + 1/3 | Não | Não | Não |
| Indenização art. 479 | Não | Não | Não |
| Desconto art. 480 | Não | Não | Não |
| Multa do FGTS | Não | Não | Não |

Cada rubrica deve carregar sua incidência parametrizada e validada contra a legislação e as tabelas do eSocial. A descrição textual da verba não deve ser usada como única fonte de incidência.

O aviso indenizado principal não integra INSS nem IRRF. Já o 13º decorrente da projeção do aviso indenizado deve ser tratado em rubrica própria, para evitar mistura com o 13º proporcional comum e permitir aplicação correta das incidências parametrizadas.

## 9. Prazos e documentos

Prazo de pagamento:

```text
Até 10 dias contados do término do contrato.
```

Documentos e artefatos do escopo inicial:

- memória de cálculo;
- TRCT;
- arquivo técnico S-2299;
- documentos/guia de FGTS quando aplicáveis.

Gerar arquivo técnico não significa transmitir, aceitar ou pagar. Recibos oficiais só devem aparecer após integração e retorno do órgão competente.

Referência operacional do S-2299: o prazo oficial do eSocial é de até 10 dias contados da data de desligamento, excluído o dia do desligamento; se o término desse prazo cair em dia não útil para fins fiscais, o envio deve ser antecipado para o dia útil imediatamente anterior. No escopo inicial, o sistema deve apenas informar esse prazo e preparar o arquivo técnico, sem declarar transmissão oficial.

## 10. Exemplos curtos

### 10.1 Dispensa sem justa causa com aviso indenizado

Dados:

```text
Salário mensal: R$ 3.000,00
Data de desligamento: 10/08/2026
Tempo de serviço: 2 anos completos
Aviso: indenizado
Férias vencidas: não
Adiantamento 13º: R$ 0,00
```

Cálculo:

```text
Dias de aviso = 30 + (2 * 3) = 36
Valor diário = 3.000 / 30 = 100
Saldo de salário = 100 * 10 = 1.000
Aviso indenizado = 100 * 36 = 3.600

Avos de 13º até agosto = 8
13º proporcional = 3.000 * 8 / 12 = 2.000

Avos de férias do período em aberto = conforme período aquisitivo
Se forem 8 avos:
Férias proporcionais = 3.000 * 8 / 12 = 2.000
1/3 = 666,67
```

Resultado antes de encargos:

```text
Saldo de salário:              R$ 1.000,00
Aviso indenizado:              R$ 3.600,00
13º proporcional:              R$ 2.000,00
Férias proporcionais + 1/3:    R$ 2.666,67
```

INSS, IRRF, FGTS e multa devem ser calculados com os parâmetros legais vigentes da competência.

### 10.2 Pedido de demissão sem cumprimento do aviso

Dados:

```text
Salário mensal: R$ 2.400,00
Data de desligamento: 12/08/2026
Aviso: não cumprido e não dispensado
```

Cálculo:

```text
Valor diário = 2.400 / 30 = 80
Saldo de salário = 80 * 12 = 960
Desconto do aviso = 80 * 30 = 2.400
```

O desconto do aviso não pode superar 30 dias de remuneração. Demais verbas proporcionais, como 13º e férias, permanecem devidas.

### 10.3 Dispensa com justa causa com férias adquiridas

Dados:

```text
Salário mensal: R$ 3.600,00
Data de desligamento: 12/08/2026
Período aquisitivo completo não gozado: sim
Período concessivo vencido: não
```

Cálculo:

```text
Saldo de salário = 3.600 / 30 * 12 = 1.440
Férias simples adquiridas = 3.600
1/3 constitucional = 1.200
```

Não pagar aviso, 13º proporcional, férias proporcionais ou multa do FGTS.

## 11. Checklist de validação

- [ ] Motivo compatível com o contrato.
- [ ] Data de desligamento, último dia trabalhado e projeção do aviso em campos separados.
- [ ] Aviso prévio calculado entre 30 e 90 dias quando devido ao empregado.
- [ ] Desconto de aviso no pedido de demissão limitado a 30 dias.
- [ ] Contrato determinado tratado como término normal ou antecipado.
- [ ] Art. 479 aplicado somente a antecipação pelo empregador sem cláusula assecuratória.
- [ ] Art. 480 aplicado somente com prejuízo comprovado e limites legais.
- [ ] Férias vencidas simples separadas de férias em dobro.
- [ ] Férias proporcionais excluídas na justa causa.
- [ ] 13º proporcional excluído na justa causa.
- [ ] INSS mensal separado de INSS do 13º.
- [ ] IRRF mensal separado de IRRF do 13º.
- [ ] Aviso indenizado excluído de INSS e IRRF.
- [ ] 13º relativo ao aviso indenizado tratado em rubrica própria, sem misturar com o aviso indenizado principal.
- [ ] Férias indenizadas excluídas de INSS, IRRF e FGTS.
- [ ] FGTS e multa apresentados fora do líquido.
- [ ] Tabelas legais vigentes carregadas por competência.
- [ ] TRCT e memória de cálculo gerados a partir das mesmas rubricas exibidas na simulação.
- [ ] Arquivo técnico não apresentado como recibo oficial sem retorno de integração.

## 12. Fontes oficiais

- CLT: https://www.planalto.gov.br/ccivil_03/decreto-lei/del5452compilado.htm
- Lei nº 4.090/1962 - 13º salário: https://www.planalto.gov.br/ccivil_03/leis/l4090.htm
- Lei nº 8.036/1990 - FGTS: https://www.planalto.gov.br/ccivil_03/leis/l8036consol.htm
- Lei nº 12.506/2011 - aviso prévio proporcional: https://www.planalto.gov.br/ccivil_03/_ato2011-2014/2011/lei/l12506.htm
- Receita Federal - tabela de incidência previdenciária: https://www.gov.br/receitafederal/pt-br/assuntos/orientacao-tributaria/pagamentos-e-parcelamentos/emissao-e-pagamento-de-darf-das-gps-e-dae/calculo-de-contribuicoes-previdenciarias-e-emissao-de-gps/tabela-de-incidencia-de-contribuicao
- Receita Federal - tabelas de IRPF/IRRF: https://www.gov.br/receitafederal/pt-br/assuntos/meu-imposto-de-renda/tabelas
- Receita Federal - verbas isentas em rescisão: https://www.gov.br/receitafederal/pt-br/assuntos/meu-imposto-de-renda/malha-fiscal/antecipacao/rendimentos-recebidos-de-empresa/fui-demitido
- eSocial - documentação técnica e MOS vigente: https://www.gov.br/esocial/pt-br/documentacao-tecnica
- eSocial - tabelas de naturezas de rubricas S-1.3: https://www.gov.br/esocial/pt-br/documentacao-tecnica/leiautes-esocial-versao-s-1-3-nt-06-2026/tabelas.html
- FGTS Digital - manual e documentação técnica: https://www.gov.br/trabalho-e-emprego/pt-br/servicos/empregador/fgtsdigital/manual-e-documentacao-tecnica
