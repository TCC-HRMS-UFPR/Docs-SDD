# HU037 – Manter Cargo

**Requisito:** RF017

**SENDO** Gestor de RH
**QUERO** Alterar dados ou inativar cargo
**PARA** Ajustar catálogo

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Abrir
**Regra** A ação de editar da linha (HU035) abre o modal com os valores atuais.

**Critério 2** Impedir inativação
**Regra** Contrato ativo vinculado impede inativar, 409 e mensagem "Não é possível inativar um cargo com contratos ativos.".

**Critério 3** Gravar
**Regra** PUT /api/cargos/{id}, mesmas validações; nova faixa vale para futuras admissões e alterações, sem revalidar existentes. Em caso de sucesso: "Cargo atualizado com sucesso."

**Critério 4** Preservar
**Regra** Sem exclusão; inativos não aparecem na admissão e edição.
