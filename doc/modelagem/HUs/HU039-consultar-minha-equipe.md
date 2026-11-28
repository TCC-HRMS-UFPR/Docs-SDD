# HU039 – Consultar Minha Equipe

**Requisito:** RF008

**SENDO** Gestor
**QUERO** Ver colaboradores dos departamentos pelos quais respondo
**PARA** Saber quem compõe minha equipe

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Incluir descendentes
**Regra** A tela usa o organograma institucional (GET /api/organograma, o mesmo da HU006) e mostra os colaboradores dos departamentos sob responsabilidade do gestor e dos departamentos abaixo deles.

**Critério 2** Exibir só institucionais
**Regra** Sem salário, CPF, endereço ou contato.

**Critério 3** Autorizar
**Regra** Gestor e Gestor RH; funcionário não vê item.
