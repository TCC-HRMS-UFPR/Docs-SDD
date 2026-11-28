# HU017 – Efetivar Contratação Funcionário Novo

**Requisito:** RF009

**SENDO** RH
**QUERO** Revisar dados e efetivar admissão
**PARA** Gerar matrícula e criar conta

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Revisar
**Regra** Somente admissão em andamento com contrato.

**Critério 2** Efetivar
**Regra** POST /api/admissoes/{id}/efetivacao; matrícula MAT- com oito dígitos, colaborador e contrato ATIVO. Repetir a efetivação de uma admissão já efetivada devolve a mesma matrícula, sem criar outra conta.

**Critério 3** Criar conta
**Regra** Keycloak colaborador-{id}, e-mail pessoal, FUNCIONARIO, senha temporária com troca obrigatória (HU005); outros perfis via HU044.

**Critério 4** Enviar instruções
**Regra** Resend envia senha temporária apenas ao e-mail pessoal, nunca na resposta, tela, log ou banco; confirmar matrícula e envio.

**Critério 5** Tratar falhas
**Regra** Falha de e-mail 503 desfaz transação e tenta remover conta; Keycloak indisponível 502; e-mail ou conta já existente 409.

**DIAGRAMA DE SEQUÊNCIA:** [DS-HU017-efetivar-contratacao-funcionario-novo.png](../diagramas/sequencia-new/imagens/DS-HU017-efetivar-contratacao-funcionario-novo.png)
