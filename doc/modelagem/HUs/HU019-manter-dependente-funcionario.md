# HU019 – Manter Dependente Funcionário

**Requisito:** RF010

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Cadastrar, alterar ou inativar os dependentes de um colaborador ativo
**PARA** Manter o cadastro familiar atualizado sem apagar seu histórico

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** A tela lista apenas dependentes ativos do colaborador.
**Regra** GET /api/colaboradores/{id}/dependentes retorna os dependentes ativos. Nome, CPF, nascimento e parentesco devem ser válidos; CPF repetido para outro dependente do mesmo colaborador é recusado.

**Critério 2** O RH pode cadastrar e editar os campos apresentados.
**Regra** POST /api/colaboradores/{id}/dependentes cria um dependente; PUT /api/colaboradores/{id}/dependentes/{dependenteId} altera um vínculo existente. Cadastrar o CPF de um dependente inativo do mesmo colaborador reativa o registro anterior. A tela não expõe atualmente controles para alterar as flags de IRRF e salário-família; ao editar, mantém os valores já retornados e, em novo cadastro, usa os valores padrão da interface.

**Critério 3** A remoção é confirmada e preserva o registro.
**Regra** Após confirmação, DELETE /api/colaboradores/{id}/dependentes/{dependenteId} marca o dependente como INATIVO. O vínculo não é apagado fisicamente, e deixa de aparecer na lista de ativos.

**Critério 4** O backend protege a elegibilidade por idade quando solicitada.
**Regra** Caso um cliente da API tente enviar elegivelSalarioFamilia=true, o serviço recusa a marcação para dependente que já tenha completado 15 anos, conforme a validação existente. Isso não substitui a apuração das condições legais do benefício.

**Critério 5** As alterações não recalculam automaticamente folhas anteriores.
**Regra** A operação registra o evento correspondente na auditoria. Os resultados da folha dependem das variáveis, fórmulas e entradas contratuais configuradas (HU038) e são aplicados em cálculos futuros; uma alteração cadastral não modifica uma folha já calculada.
