# HU036 – Cadastrar Cargo

**Requisito:** RF017

**SENDO** Gestor de RH
**QUERO** Cadastrar cargo com faixa e CBO
**PARA** Respeitar limites de remuneração

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Validar
**Regra** Título, piso e teto obrigatórios, não negativos, até duas casas. Mensagens: "Informe o título do cargo.", "Informe um piso válido." e "Informe um teto válido.". Valores com até 2 casas decimais.

**Critério 2** Validar faixa
**Regra** Teto maior que piso. A tela avisa "O teto salarial deve ser maior que o piso salarial." e não envia. O backend repete a regra e responde 400 com a mesma mensagem.

**Critério 3** Gravar
**Regra** POST /api/cargos, confirmar. Em caso de sucesso: "Cargo cadastrado com sucesso.".

**Critério 4** Aplicar
**Regra** Na admissão (HU016) e na edição de contrato (HU020), a remuneração fora da faixa é recusada com "A remuneração deve respeitar a faixa salarial do cargo.". Só cargos ativos aparecem nessas telas.
