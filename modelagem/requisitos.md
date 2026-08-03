# APÊNDICE A - REQUISITOS FUNCIONAIS

## Sem perfil

**RF001 – Realizar Login**
Descrição: o usuário realiza login através da validação das credenciais inseridas (login e senha), recebendo os acessos devidos à sua role através de um token de sessão.

**RF002 – Recuperar senha**
Descrição: o usuário insere seu login e, com base em seu cadastro (telefone ou e-mail), recebe um código de uso único para inserir e, então, redefinir sua senha.

**RF003 – Realizar primeiro acesso [talvez, modal]**
Descrição: o usuário substitui sua senha inicial temporária para uma senha de sua preferência

## Perfil: Funcionário

**RF004 – Visualizar páginal inicial**
Descrição: Apresenta a tela de boas-vindas ao colaborador logado, renderizando dinamicamente os menus e atalhos de acordo com as permissões do seu perfil de acesso.

**RF005 – Consultar cadastro pessoal**
Descrição: o usuário deve poder consultar as informações de seu próprio cadastro (inclui dependentes, temos que verificar a listagem completa das informações), bem como solicitar alterações.

**RF006 – Alterar senha**
Descrição: o usuário deve poder alterar a senha de sua própria conta (este requisito pode ser invalidado dependendo da nossa implementação do sistema de autenticação).

**RF007 – Consultar histórico na empresa**
Descrição: o usuário deve poder consultar o seu histórico de progressão dentro da organização (cargo, tempo de início e fim da ocupação do cargo).

**RF008 – Consultar organograma**
Descrição: o usuário deve poder consultar quais são os integrantes de sua equipe, o organograma da organização, bem como consultar as informações públicas de um funcionário qualquer presente no organograma.

**RF009 – Consultar holerites**
Descrição: Permite ao funcionário listar seus contracheques gerados, filtrando-os por ano, detalhando proventos/descontos e permitindo a exportação do demonstrativo em PDF.

**RF010 – Consultar informes de Rendimentos**
Descrição: Disponibiliza para download o documento anual consolidado contendo os rendimentos tributáveis, retenções de imposto e deduções, utilizado pelo funcionário para realizar sua declaração de Imposto de Renda.

**RF011 – Solicitar Férias**
Descrição: O funcionário visualiza seus períodos aquisitivos vencidos e o saldo de dias. Ao selecionar um período válido, preenche o formulário informando a data de início, dias de gozo e se deseja optar pelo abono pecuniário (venda de 1/3) ou adiantamento do 13º, enviando o pedido para o gestor

**RF012 – Consultar férias quitadas**
Descrição: Histórico de consultas onde o colaborador pode visualizar todos os períodos de férias que ele já gozou e recebeu no passado, com opção de baixar a segunda via do recibo.

**RF013 – Consultar calendário de férias**
Descrição: Exibição de um calendário mensal onde o funcionário consegue ver, em formato de grade/grid, os dias exatos em que suas férias estão agendadas ou acontecendo.

## Perfil: Gestor

**RF014 – Pesquisar Subordinados**
Descrição: Permite visualizar a listagem e os dados básicos dos profissionais que compõem a sua equipe direta na árvore hierárquica.

**RF015 – Solicitar promoção [suspenso]**
Descrição: O gestor pode abrir um chamado/fluxo indicando uma proposta de alteração de cargo ou salário para um membro da sua equipe, enviando a solicitação para a auditoria e aprovação final do RH.

**RF016 - Solicitação de movimentação de funcionário [suspenso]**
Descrição: o usuário deve poder solicitar a movimentação de funcionários subordinados (aprovação do RH?).

**RF017 - Aprovação de solicitação férias**
Descrição: Visualiza os pedidos de férias de sua equipe, podendo aprovar ou rejeitar (e inserir uma justificativa)

## Perfil: Funcionário de RH – herda de Funcionário

**RF018 - Admissão de funcionário**
Descrição: o usuário deve poder realizar o cadastro de novo funcionário, incluindo dependentes (dispara criação da conta).

**RF019 - Edição cadastral/contratual de funcionário**
Descrição: Permite ao operador alterar e atualizar dados contratuais (como evolução salarial ou alteração de carga horária) ou cadastrais de funcionários já ativos na base.

**RF020 – Calcular Recibo de Férias**
Descrição: Processamento individualizado das férias de um funcionário. O sistema calcula os valores brutos, o 1/3 constitucional, gera os descontos de INSS/IRRF proporcionais das férias e emite o recibo em PDF para pagamento antecipado (2 dias antes do gozo).

**RF021 – Processar Rescisão Contratual**
Descrição: Realiza a simulação e o processamento do encerramento do vínculo de um colaborador, separando contrato de trabalho e estágio. Para vínculo empregatício, considera motivo, iniciativa, contrato, aviso prévio, datas distintas de aviso, último dia trabalhado, desligamento e projeção, além de jornada, férias, folha, FGTS e parâmetros aplicáveis, gerando memória de cálculo, TRCT e documentos técnicos pertinentes. Para estágio, considera o Termo de Compromisso, bolsa, auxílios e recesso proporcional não usufruído, gerando memória de cálculo e Termo de Realização, sem aplicar verbas ou prazo exclusivos da CLT. O vínculo correspondente somente é encerrado após aprovação do Gestor de RH e na data efetiva registrada.

**RF022 - Importação de eventos de Jornada**
Descrição: O usuário pode realizar a carga de arquivos externos contendo os totais consolidados de horas trabalhadas, horas extras, faltas e atrasos do período para alimentar o cálculo da folha.

**RF023 – Cadastro de Templates de Contrato**
Descrição: Permite a criação, edição e manutenção de modelos (templates) de contratos de trabalho padronizados pela empresa. Esses templates deixam pré-configurados o cargo, tipo de vínculo (ex: CLT, Estágio), a jornada de trabalho padrão, as regras de benefícios e as rubricas fixas obrigatórias de cada categoria. O objetivo é servir de base automatizada para agilizar o fluxo de admissão de novos funcionários realizado pelo RH Operacional.

**RF024 – Cadastro de contratos (vinculação de rubricas)**
Descrição: Associar verbas fixas ou recorrentes diretamente ao contrato de funcionários específicos para que sejam consideradas automaticamente no mês.

**RF025 - Processamento de folha mensal**
Descrição: executar o motor de cálculo da folha de pagamento, processando os salários base, adicionais (insalubridade, periculosidade, noturno, DSR), cálculos proporcionais de admissão/demissão, descontos e tributos (INSS, FGTS, IRRF).

## Perfil: Gestor de RH – herda de Gestor

**RF026 – Cadastro e configuração de rubricas**
Descrição: Permite cadastrar verbas de proventos ou descontos, definindo suas fórmulas de cálculo manuais ou automáticas e suas incidências tributárias base (INSS, FGTS, IRRF).

**RF027 – Cadastro de estruturas organizacionais**
Descrição: Permite gerenciar as tabelas de cargos, jornadas padrão de trabalho e tipos de contrato aceitos pela empresa.

**RF028 – Cadastrar Cargos**
Descrição: Permite gerenciar o catálogo de cargos da empresa, definindo nomes, descrições e faixas salariais de referência. O cargo cadastrado atua como o vinculador direto do perfil de usuário no sistema. Modificações ou criações de cargos alteram ou definem as permissões de acesso, visualização de telas e alçadas de aprovação que aquele profissional terá na plataforma.

**RF029 – Fechar Folha de pagamento**
Descrição: Encerra oficialmente a competência mensal calculada pelo RH. Esta ação trava o mês contra novas edições e publica automaticamente os holerites no portal de todos os funcionários.

**RF030 – Reabrir Folha de pagamento**
Descrição: Permite desbloquear uma competência previamente fechada para correções excepcionais, gerando obrigatoriamente um registro detalhado na trilha de auditoria (logs).

---

# APÊNDICE B - REQUISITOS NÃO FUNCIONAIS

**RNF001 - Acessibilidade Web**
Descrição: O sistema deve ser operado totalmente via navegador web e possuir interface responsiva que permita a visualização de escalas e preenchimento de formulários.

**RNF002 - Segurança e Privacidade (LGPD)**
Descrição: O sistema deve garantir o controle de acesso por perfis (RH, Gestor e Funcionário), assegurando que dados sensíveis de folha de pagamento e avaliações sejam visíveis apenas a usuários autorizados.

**RNF003 - Persistência e Integridade de Dados**
Descrição: O sistema deve garantir que, em caso de queda de conexão durante o preenchimento de formulários longos (como Onboarding ou Avaliação), os dados não submetidos sejam preservados para recuperação posterior.

**RNF004 - Auditabilidade de Registros**
Descrição: O sistema deve manter trilha de auditoria imutável das operações críticas, incluindo criação, envio para aprovação, aprovação, rejeição, alteração de status e geração ou falha de documentos. Cada registro deve conter, quando aplicável, identificador da transação, operador, papel, módulo, ação, descrição, data e hora, endereço IP, navegador e valores anteriores e posteriores, com acesso restrito e proteção compatível com a LGPD.
