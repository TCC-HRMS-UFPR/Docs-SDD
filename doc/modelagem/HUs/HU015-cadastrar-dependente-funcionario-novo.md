# HU015 – Cadastrar Dependente Funcionário Novo

**Requisito:** RF009

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Informar os dependentes do novo colaborador durante a admissão
**PARA** Registrar corretamente os vínculos familiares para consultas e configurações posteriores

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** É possível continuar a admissão sem dependentes.
**Regra** Quando a resposta é "Não", o sistema envia uma lista vazia e permite avançar. Se a resposta é "Sim", exige pelo menos um dependente válido antes do avanço; a mensagem orienta a adicionar alguém ou indicar que não há dependentes.

**Critério 2** Os dados cadastrais devem ser consistentes.
**Regra** Nome, CPF válido, data de nascimento anterior à data atual e grau de parentesco são obrigatórios. O CPF é normalizado para apenas dígitos; não podem existir dois dependentes com o mesmo CPF na lista da admissão. O backend também verifica duplicidade no conjunto recebido.

**Critério 3** A lista pode ser alterada antes da efetivação.
**Regra** O usuário pode adicionar ou remover dependentes e retornar ao passo anterior. Ao reabrir a etapa, os dependentes gravados são carregados da admissão em andamento. Remover alguém da lista e salvar inativa o vínculo anterior, preservando os registros.

**Critério 4** O avanço persiste os vínculos.
**Regra** PUT /api/admissoes/{id}/dependentes envia a lista completa para o backend, que a associa ao colaborador em admissão, e não diretamente ao contrato. Com sucesso, a navegação segue para os documentos (HU043).

**Critério 5** O formulário representa as opções atualmente implementadas.
**Regra** Nesta etapa não há caixas de seleção para incidência de IRRF ou elegibilidade de salário-família. A interface envia ambas as marcações como false por padrão. Esses indicadores existem no modelo de dados, mas a tela de admissão não permite configurá-los.

**Critério 6** O cadastro de dependente não determina sozinho os valores da folha.
**Regra** As deduções e os benefícios dependem das entradas e fórmulas configuradas no motor e no contrato (HU027 a HU029 e HU038). Não se deve afirmar que marcar salário-família provoca dedução de IRRF: são regras distintas.
