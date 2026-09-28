# Mapeamento de telas, perfis e endpoints

Notas do mapeamento top-down com o objetivo de alinhar telas e
permissões.

## Perfis e herança

Quem é quem:

- **Funcionário** — a base. Todo mundo logado é funcionário.
- **Gestor** — funcionário com equipe.
- **Funcionário de RH** — funcionário que opera o RH.
- **Gestor de RH** — gestor e funcionário de RH ao mesmo tempo.

Levando em consideração o `requisitos.md` 
Temos que o Gestor de RH herda só de Gestor. Precisamos dizer que
ele também é Funcionário de RH. Para que ele possa enxergar as telas de RH
que deveria enxergar.

Regra combinada: a role no token é a principal; quem expande as roles implícitas
é o código, com a mesma regra no frontend e no backend.

```
Funcionário
   ├── Gestor
   └── Funcionário de RH
         └── Gestor de RH (também é Gestor)
```

## Telas por perfil

### Todo mundo logado

Página inicial, meu cadastro, holerites, informes de rendimento, histórico na
empresa, organograma/colegas, solicitar férias, minhas solicitações, calendário
de férias, férias quitadas, trocar senha.

### Gestor e Gestor de RH

Minha equipe, aprovar férias.

### Funcionário de RH e Gestor de RH

Funcionários (pesquisar/editar), admissão, recibo de férias, rescisão, jornada,
templates de contrato, contratos e rubricas, folha de pagamento.

### Só Gestor de RH

Rubricas, cargos, departamentos, estabelecimentos, empresa, fechamento de folha,
auditoria/logs.

## Casos com pequena variação por perfil

São os casos de uso que foram ocultados no diagrama porque "parecem iguais", mas
mudam um detalhe de uma role para outra.

| Tela | Funcionário | Gestor | RH |
| --- | --- | --- | --- |
| Funcionários | Organograma | Só a própria equipe | Busca completa + editar |
| Férias | Solicita e acompanha | Aprova as da equipe | Calcula o recibo |
| Folha de pagamento | — | — | Processa/revisa; o Gestor de RH ainda vê Fechar/Reabrir |
| Página inicial | Atalhos de funcionário | Atalhos de gestão | Atalhos de RH |

No diagrama, o caminho é separar essas variações em casos de uso próprios em vez
de escondê-las.

## Endpoints e body

O contrato de cada ação de tela: método, caminho, o que vai no body, o que volta
e quem pode chamar. Exemplos para fechar o padrão; a lista completa fecha junto
com a aprovação das telas.

### Fechar folha

```
POST /api/folha/competencias/2026-08/fechar
Body: { "justificativa": "Folha conferida" }
Resposta: { "status": "FECHADA", "fechadaPor": "...", "fechadaEm": "..." }
Quem pode: só Gestor de RH (403 para os outros)
```

### Solicitar férias

```
POST /api/ferias/solicitacoes
Body: { "dataInicio": "2026-10-01", "dias": 15, "abonoPecuniario": false }
Resposta: { "id": 1, "status": "PENDENTE" }
Quem pode: todos os funcionários
```

### Listar holerites

```
GET /api/holerites?ano=2026
Body: nenhum
Resposta: [ { "competencia": "2026-08", "totalLiquido": 3200.0, "urlPdf": "..." } ]
Quem pode: todos os funcionários (cada um vê só os seus)
```

## Header e menu lateral

- Header (topo): nome do usuário, badge do perfil, botão sair.
- Menu lateral: as quatro seções de telas acima, cada item aparece conforme o
  perfil logado.
- O botão Fechar/Reabrir folha fica dentro da tela de Folha de pagamento, visível
  só para o Gestor de RH.

## Pendências

- Corrigir a herança no `requisitos.md`: Gestor de RH herda de Gestor **e** de
  Funcionário de RH.
- Numerar/separar no diagrama de casos de uso os que ficaram ocultos (fechar e
  reabrir competência, primeiro acesso, cadastro de departamento, etc.).
