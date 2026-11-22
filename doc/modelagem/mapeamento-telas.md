# Mapeamento de telas, perfis e endpoints

Telas e permissões do sistema entregue (revisado em 21/11/2026).

## Perfis e herança

- **Funcionário** — a base. Todo mundo logado é funcionário.
- **Gestor** — funcionário com equipe.
- **Funcionário de RH** — funcionário que opera o RH.
- **Gestor de RH** — gestor e funcionário de RH ao mesmo tempo.

A herança é feita no Keycloak: cada grupo já inclui os papéis abaixo dele no token. O backend confere o papel em cada rota; o frontend só esconde o que o perfil não pode usar.

```
Funcionário
   ├── Gestor
   └── Funcionário de RH
         └── Gestor de RH (também é Gestor)
```

## Telas por perfil

### Todo mundo logado

Página inicial com atalhos, meus holerites, organograma (com o perfil institucional de cada colaborador), segurança da conta.

### Gestor e Gestor de RH

Minha equipe.

### Funcionário de RH e Gestor de RH

Admissões (em andamento e nova), colaboradores (pesquisar e editar dados pessoais, dependentes, contrato, configuração da folha e holerites), folha de pagamento (competências, eventos de jornada, revisão dos cálculos).

### Só Gestor de RH

Motor de cálculo, trilha de auditoria, permissões, empresa, cargos, jornadas, departamentos, estabelecimentos. Na revisão da folha, só ele escolhe o upload em uso e fecha, publica, despublica ou reabre a competência.

## Casos com pequena variação por perfil

| Tela | Funcionário | Gestor | RH |
| --- | --- | --- | --- |
| Colaboradores | Organograma | Organograma e a própria equipe | Busca completa e edição |
| Folha de pagamento | Só os próprios holerites publicados | Idem | Processa e revisa; o Gestor de RH também fecha, publica e reabre |
| Alteração contratual | — | — | Funcionário de RH altera jornada e tipo; cargo, departamento e remuneração só o Gestor de RH |
| Página inicial | Atalhos de funcionário | Mais "Minha equipe" | Mais os atalhos de RH |

## Endpoints e body

Três exemplos do padrão; os demais endpoints estão na **Regra** de cada HU.

### Fechar folha

```
PATCH /api/fluxos-calculo/FOLHA_PAGAMENTO/competencias/2026-10
Body: { "status": "FECHADA" }
Resposta: { "ano": 2026, "mes": "OUTUBRO", "status": "FECHADA", "totalBrutoCalculado": ..., ... }
Quem pode: só Gestor de RH (403 para os outros)
```

Para reabrir, o body é `{ "status": "CALCULADA", "justificativa": "..." }`, com 20 a 500 caracteres.

### Enviar eventos de jornada

```
POST /api/fluxos-calculo/FOLHA_PAGAMENTO/competencias/2026-11/uploads
Body: [ { "matricula": "MAT-00000003", "entradas": { "HORAS_EXTRAS_50": 6, "FALTAS_DIAS": 1 } } ]
Resposta: 201 { "id": 6, "status": "CALCULANDO", "contratosAusentes": [...], ... }
Quem pode: Funcionário de RH e Gestor de RH com conta de colaborador
```

### Listar holerites

```
GET /api/eu/minhas-folhas/competencias
Body: nenhum
Resposta: [ { "ano": 2026, "mes": "SETEMBRO" }, ... ]
Quem pode: todos os perfis funcionais; o backend identifica o colaborador pelo token
```

## Header e menu lateral

- Header (topo): marca, badge do perfil e botão sair.
- Menu lateral: seções Geral, Gestão, Operações RH e Gestão RH; cada item aparece conforme o perfil logado. A página inicial usa a mesma regra para os atalhos.
