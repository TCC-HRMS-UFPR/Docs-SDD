# Modelagem do Módulo de Folha de Pagamento

## Objetivo

Descrever as classes do módulo de folha como foram implementadas (`backend/src/main/java/br/ufpr/hrms/modulo/folha_pagamento/model`) e registrar o que mudou em relação à modelagem inicial da sprint. Revisado em 21/11/2026. O diagrama de classes está em `diagramas/classes/rubricas-oficial.drawio`.

## Requisitos relacionados

- RF022 – Importação de eventos de jornada
- RF024 – Configuração da folha do contrato
- RF025 – Processamento de folha mensal
- RF026 – Configuração do motor de cálculo
- RF029 – Fechar e publicar a folha de pagamento
- RF030 – Reabrir folha de pagamento
- RNF002 – Segurança e Privacidade
- RNF004 – Auditabilidade de Registros

## Ideia central

A folha não tem regras trabalhistas no código. Tudo o que entra no cálculo é uma **variável** de um fluxo de cálculo, e cada cálculo é uma expressão que cita outras variáveis (`#NOME`). As variáveis formam um grafo acíclico, calculado em ordem topológica para cada contrato. Rubrica é a variável marcada como provento, desconto ou informativo. Os cenários de mensalista, horista, aprendiz e estagiário são configurações desse mesmo motor.

## Fluxo do processamento

1. O RH abre a competência (mês e ano), que passa a existir em todos os fluxos habilitados.
2. O RH envia os eventos de jornada (um upload com as entradas de cada matrícula).
3. O upload é gravado e calculado em segundo plano: para cada contrato, o motor lê as entradas do upload, a remuneração e os valores do contrato e calcula todas as variáveis.
4. O RH revisa as folhas; o Gestor de RH escolhe o upload que vale, fecha a competência e, depois, publica os holerites.
5. Uma competência fechada pode ser reaberta com justificativa, registrada na auditoria.

## Classes

| Classe | Responsabilidade |
| --- | --- |
| `FluxoCalculo` | Agrupa as variáveis de um tipo de cálculo. Hoje há só `FOLHA_PAGAMENTO`, criado pelo seed. |
| `Variavel` | Nó do cálculo, com nome, tipo (`ENTRADA`, `CONTRATUAL`, `CALCULO`, `CALCULO_CONTRATUAL`), tipo de rubrica opcional e obrigatoriedade (só entradas). Exclusão lógica. |
| `Calculo` | Subclasse de `Variavel` para os tipos calculados; guarda a expressão. |
| `Competencia` | Mês e ano (tipo `ORDINARIA`). |
| `StatusCompetenciaFluxoCalculo` | A competência num fluxo: status (ABERTA, CALCULADA, FECHADA, PUBLICADA), upload em uso, totais e versão para controle de concorrência. Concentra as transições. |
| `Upload` | Um envio de eventos de jornada, com responsável, horário, status (CALCULANDO, CALCULADO, FALHO), motivo da falha e contratos que ficaram de fora. |
| `EntradaColaborador` e `Entrada` | Linhas do upload: um contrato e os valores das suas entradas. |
| `EntradaContratual` | Valor de uma variável `CONTRATUAL` num contrato (ex.: dependentes, horas mensais). Mantido pelo módulo de colaboradores. |
| `AssociacaoCalculoContratual` | Liga um `CALCULO_CONTRATUAL` aos contratos em que ele vale (ex.: vale-transporte). |
| `FolhaPagamento` | Resultado de um contrato num upload: totais de proventos e descontos e salário líquido. |
| `ValorCalculado` | Valor de cada variável naquela folha, com a linha de `EntradaContratual` de origem quando houver. |

## O que mudou em relação à modelagem inicial

| Proposta inicial | Como ficou | Motivo |
| --- | --- | --- |
| `Rubrica` com código eSocial, tipo de valor e incidências | `Variavel` com `tipoRubrica`; as incidências estão nas fórmulas das bases | Um só conceito para todo o cálculo (D-07, D-25). |
| `ContratoRubrica` | `EntradaContratual` e `AssociacaoCalculoContratual` | Separar valores do contrato de cálculos habilitados. |
| `EventoJornada` com colunas fixas | `EntradaColaborador` e `Entrada`, por nome de variável | As entradas são configuráveis. |
| `ItemFolha`, `MemoriaCalculo` | `ValorCalculado` (rubricas e valores intermediários) | O mesmo registro serve ao holerite e à memória de cálculo. |
| `Holerite` | Visão da `FolhaPagamento` no frontend, com impressão em PDF pelo navegador | Não há documento gerado no servidor (D-11). |
| `TabelaINSS`, `TabelaIRRF`, `ParametroFGTS` | Expressões e valores do contrato (`ALIQUOTA_FGTS`), editados na tela do motor | Tabelas ficam no editor do frontend (D-26). |
| `HistoricoProcessamentoFolha` | Histórico de `Upload` e `EventoAuditoria` | Cada envio já é um registro imutável. |

## Integrações com outros módulos

- **Colaboradores e contratos:** a folha lê a remuneração (`REMUNERACAO`) e a configuração do contrato vigente; o módulo de colaboradores mantém `EntradaContratual` e `AssociacaoCalculoContratual`.
- **Identidade:** o responsável pelo upload e o dono das folhas consultadas são resolvidos pelo `sub` do token.
- **Auditoria:** criação e exclusão de competência, uploads, cálculos, seleção de upload e transições de status geram eventos; a reabertura guarda a justificativa.
