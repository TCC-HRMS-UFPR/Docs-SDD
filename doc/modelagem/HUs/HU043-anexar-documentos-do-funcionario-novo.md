# HU043 – Anexar Documentos do Funcionário Novo

**Requisito:** RF009

**SENDO** RH
**QUERO** Anexar documentos entregues pelo colaborador
**PARA** Guardar cópias usadas na contratação

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Opcional
**Regra** Sem anexos pode avançar.

**Critério 2** Validar
**Regra** PDF, JPEG, PNG até 10 MiB; backend verifica assinatura; inválido 400; tipo e arquivo obrigatórios para envio.

**Critério 3** Armazenar privado
**Regra** POST /api/admissoes/{id}/documentos multipart, R2 privado; banco guarda tipo, nome, tamanho, SHA-256, data; auditoria; sem chave ou URL pública.

**Critério 4** Baixar
**Regra** GET /api/admissoes/{id}/documentos/{documentoId}/download com token.

**Critério 5** Restringir estado
**Regra** Só em andamento recebe anexos; efetivada ou cancelada somente leitura.

**Critério 6** Indisponibilidade
**Regra** R2 não configurado 503, avisar e permitir avanço.

**Critério 7** Autorizar
**Regra** FUNCIONARIO_RH ou GESTOR_RH.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU043-anexar-documentos-do-funcionario-novo.png](../diagramas/sequencia-new/imagens/DS-HU043-anexar-documentos-do-funcionario-novo.png)
