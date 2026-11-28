# HU041 – Manter Departamento

**Requisito:** RF016

**SENDO** Gestor de RH
**QUERO** Alterar dados e gestor responsável
**PARA** Acompanhar estrutura e liderança

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Abrir
**Regra** HU030 carrega valores; gestor pode ser retirado.

**Critério 2** Impedir ciclo
**Regra** Não pode ser pai de si ou de ancestrais, 400.

**Critério 3** Validar mudança de estabelecimento
**Regra** Recusar 400 se filhos em outro estabelecimento.

**Critério 4** Gravar
**Regra** PUT /api/departamentos/{id}, mesmas validações; atualizar Minha equipe (HU039) dos gestores.

**Critério 5** Preservar
**Regra** Sem exclusão.
