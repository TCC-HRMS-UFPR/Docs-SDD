# HU006 – Consultar Organograma

**Requisito:** RF006

**SENDO** Funcionário
**QUERO** Consultar a estrutura de departamentos e os colaboradores ativos
**PARA** Localizar pessoas, áreas e responsáveis dentro da empresa

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** O sistema apresenta apenas a estrutura institucional e os profissionais ativos.
**Regra** A tela consulta GET /api/organograma. O retorno contém departamentos, unidades, cargos e pessoas ativos, sem dados pessoais sensíveis, remunerações ou informações bancárias. O acesso é permitido aos perfis funcionais e negado ao Administrador técnico sem perfil funcional.

**Critério 2** A busca e os filtros modificam o recorte visualizado.
**Regra** Nome ou cargo podem ser pesquisados em conjunto com unidade, departamento e cargo. Quando nenhum resultado corresponde ao filtro, a tela informa "Nenhum colaborador encontrado com os termos informados" e oferece a revisão dos filtros.

**Critério 3** O usuário pode explorar a estrutura de duas formas.
**Regra** No modo gráfico, pode navegar pela área de desenho, ajustar o zoom, reorganizar e ajustar o conteúdo à tela. Na visualização em lista, os departamentos e colaboradores aparecem em estrutura acessível, com possibilidade de expandir ou recolher áreas quando aplicável.

**Critério 4** Selecionar uma pessoa abre seu perfil institucional.
**Regra** O clique em um card ou item da lista abre o modal da HU007. A tela mantém o contexto dos filtros e restaura o foco ao elemento de origem quando o modal é fechado.

**Critério 5** O sistema trata falhas e estruturas incompletas.
**Regra** Durante o carregamento é mostrado um indicador; em erro, há mensagem e opção "Tentar novamente". Áreas sem vínculo hierárquico consistente podem ser exibidas separadamente, acompanhadas de aviso, sem mostrar dados pessoais adicionais.
