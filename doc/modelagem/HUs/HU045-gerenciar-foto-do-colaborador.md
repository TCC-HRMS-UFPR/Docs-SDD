# HU045 – Gerenciar Foto do Colaborador

**Requisito:** RF010, RF006

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Adicionar, substituir ou remover a foto de um colaborador ativo
**PARA** Manter sua identificação visual atualizada nas telas institucionais

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** A foto só pode ser alterada pelo RH.
**Regra** PUT /api/colaboradores/{id}/foto e DELETE /api/colaboradores/{id}/foto exigem FUNCIONARIO_RH ou GESTOR_RH e um colaborador ativo. Funcionário ou Gestor sem perfil de RH pode apenas consultar a foto institucional.

**Critério 2** A seleção valida o arquivo antes do envio.
**Regra** O frontend permite imagens JPEG ou PNG de até 2 MiB. O backend valida e normaliza o conteúdo para PNG antes de armazenar; formatos inválidos ou imagens não processáveis são recusados.

**Critério 3** A atualização respeita a versão atual da foto.
**Regra** O frontend envia a versão conhecida no cabeçalho HTTP If-Match. Se outra operação alterou a foto, a requisição é recusada por conflito de versão e a tela informa que deve ser atualizada.

**Critério 4** A imagem é privada e consultada pela aplicação.
**Regra** GET /api/colaboradores/{id}/foto devolve a imagem PNG com autenticação, sem disponibilizar URL pública permanente nem a chave do objeto. Sem foto, a resposta é 204 e a interface mostra o avatar com iniciais.

**Critério 5** Remover a foto não remove o colaborador.
**Regra** A ação limpa a referência da foto do cadastro e solicita a remoção do objeto anterior por rotina de compensação. As alterações são registradas na auditoria como FOTO_COLABORADOR_ATUALIZADA ou FOTO_COLABORADOR_REMOVIDA.

**Critério 6** Uma falha não deve ocultar a foto anterior indevidamente.
**Regra** Se o armazenamento estiver indisponível ou a operação falhar, a interface apresenta erro e preserva a versão anterior. A limpeza de objetos externos pendentes é tratada pelo mecanismo de compensação do backend.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU045-gerenciar-foto-do-colaborador.png](../diagramas/sequencia-new/imagens/DS-HU045-gerenciar-foto-do-colaborador.png)
