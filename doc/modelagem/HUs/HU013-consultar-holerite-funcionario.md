# HU013 – Consultar Holerite Funcionário

**Requisito:** RF007, RF010

**SENDO** Funcionário de RH ou Gestor de RH
**QUERO** Abrir holerite de colaborador numa competência
**PARA** Esclarecer dúvidas e conferir cálculo antes ou depois da publicação

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Consultar matrícula
**Regra** O frontend chama GET .../competencias/{AAAA-MM}/uploads/{idUploadUtilizado}/folhas/{matricula}.

**Critério 2** Indicar prévia
**Regra** Enquanto a competência não estiver Publicada, aparece "Prévia: competência ..., ainda não visível ao colaborador.".

**Critério 3** Informar ausência
**Regra** Se a API responder 404, a seção mostra "O contrato não tem folha no upload em uso desta competência.".
