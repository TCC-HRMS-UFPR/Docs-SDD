# APÊNDICE A - REQUISITOS FUNCIONAIS

A numeração original foi mantida; os números que faltam são de requisitos retirados do escopo em novembro de 2026.

Perfis: o Gestor e o Funcionário de RH herdam as permissões do Funcionário; o Gestor de RH acumula as do Gestor e as do Funcionário de RH. O Administrador é um perfil técnico, sem acesso às funções de RH.

## Sem perfil

**RF001 – Realizar Login**
Descrição: o usuário entra com o e-mail pessoal e a senha. A autenticação é feita pelo Keycloak, que devolve um token com os perfis do usuário.

**RF002 – Recuperar senha**
Descrição: o usuário informa o e-mail de acesso e recebe um link de uso único, válido por 10 minutos, para definir uma nova senha.

**RF003 – Realizar primeiro acesso**
Descrição: no primeiro login após a admissão, o usuário troca a senha temporária recebida por e-mail por uma senha própria.

## Perfil: Funcionário

**RF004 – Visualizar página inicial**
Descrição: apresenta a tela de boas-vindas ao colaborador logado, com atalhos para as funções permitidas ao seu perfil.

**RF006 – Gerenciar a segurança da conta**
Descrição: o usuário altera a própria senha e configura a autenticação em dois fatores (aplicativo autenticador) e o acesso por chave de acesso (passkey).

**RF008 – Consultar organograma**
Descrição: o usuário consulta a estrutura de departamentos da empresa e as informações institucionais de qualquer colaborador presente no organograma (nome, cargo, departamento, estabelecimento). Dados pessoais e salariais não aparecem.

**RF009 – Consultar holerites**
Descrição: o funcionário lista as competências da folha já publicadas pelo RH e vê o holerite de cada uma, com proventos, descontos, informativos e valor líquido. O PDF é gerado pela impressão do navegador.

## Perfil: Gestor

**RF014 – Pesquisar Subordinados**
Descrição: o gestor consulta os colaboradores dos departamentos sob sua responsabilidade, incluindo os departamentos subordinados a eles, com dados institucionais.

## Perfil: Funcionário de RH – herda de Funcionário

**RF018 - Admissão de funcionário**
Descrição: o RH cadastra o novo funcionário em etapas (dados pessoais, dependentes, documentos, contrato e revisão). A efetivação gera a matrícula, cria a conta de acesso e envia a senha temporária por e-mail.

**RF019 - Edição cadastral/contratual de funcionário**
Descrição: o RH altera dados pessoais e dependentes de funcionários ativos, com histórico das alterações, e registra alterações contratuais com data de vigência. Cargo, departamento e remuneração só podem ser alterados pelo Gestor de RH.

**RF022 - Importação de eventos de Jornada**
Descrição: o RH envia, para uma competência aberta, um arquivo CSV com uma linha por matrícula e uma coluna por entrada do motor de cálculo (horas extras, faltas, horas trabalhadas etc.). O arquivo é conferido antes do envio, com os erros indicados por linha, e o cálculo da folha começa assim que ele é aceito.

**RF024 – Configuração da folha do contrato**
Descrição: o RH informa os valores do contrato usados pelo motor (por exemplo, dependentes para o IRRF, horas mensais, percentual de insalubridade) e associa cálculos específicos ao contrato. A tela aponta os valores ainda não preenchidos. Alterações não mudam folhas já calculadas.

**RF025 - Processamento de folha mensal**
Descrição: a cada envio de eventos de jornada, o motor calcula a folha de todos os contratos do arquivo a partir das variáveis e fórmulas configuradas: salário (mensal, proporcional aos dias trabalhados ou por hora), adicionais, repouso semanal remunerado, descontos e tributos (INSS, IRRF, FGTS). O RH revisa as folhas calculadas e escolhe qual envio vale para a competência.

## Perfil: Gestor de RH – herda de Gestor e de Funcionário de RH

**RF026 – Configuração do motor de cálculo**
Descrição: o Gestor de RH cadastra e altera as variáveis do cálculo (entradas do mês, valores do contrato e cálculos) e suas fórmulas. Rubrica é a variável marcada como provento, desconto ou informativo, e aparece no holerite. Faixas como as tabelas de INSS e IRRF são editadas em forma de tabela. As incidências tributárias são expressas nas fórmulas das bases de cálculo.

**RF027 – Cadastro de estruturas organizacionais**
Descrição: permite gerenciar empresa, estabelecimentos, departamentos e jornadas de trabalho.

**RF028 – Cadastrar Cargos**
Descrição: permite gerenciar o catálogo de cargos da empresa, definindo nomes, classificações ocupacionais e faixas salariais de referência.

**RF029 – Fechar e publicar a folha de pagamento**
Descrição: o Gestor de RH fecha a competência calculada, o que bloqueia novos envios de eventos de jornada. Em um segundo passo, publica a competência, e os holerites passam a aparecer para os funcionários. A publicação pode ser desfeita.

**RF030 – Reabrir Folha de pagamento**
Descrição: o Gestor de RH reabre uma competência fechada para correções. A reabertura exige uma justificativa de 20 a 500 caracteres, registrada na trilha de auditoria.

**RF031 – Gerenciar permissões de acesso**
Descrição: o Gestor de RH consulta os perfis de acesso de um colaborador ativo e atribui ou retira os perfis de Gestor e de Funcionário de RH. Não altera a própria conta nem contas de Gestor de RH ou de Administrador. Cada alteração encerra as sessões do colaborador e é registrada na auditoria.

---

# APÊNDICE B - REQUISITOS NÃO FUNCIONAIS

**RNF001 - Acessibilidade Web**
Descrição: o sistema deve ser operado totalmente via navegador web e possuir interface responsiva, com rótulos, navegação por teclado e mensagens de erro compreensíveis.

**RNF002 - Segurança e Privacidade (LGPD)**
Descrição: o controle de acesso é feito no servidor, por perfil e pelo escopo do recurso. Cada tela mostra só os dados pessoais necessários à sua finalidade, e o funcionário vê apenas as próprias folhas, identificado pelo token e nunca por um identificador enviado pela tela.

**RNF004 - Auditabilidade de Registros**
Descrição: o sistema registra as operações críticas (admissão, alterações de cadastro e de configuração da folha, envios, cálculos, fechamento, reabertura e publicação da folha, mudanças de perfil) com a conta que as fez, a ação, o registro afetado, a data e a hora e, quando a operação exige, a justificativa. O Gestor de RH consulta a trilha pelo sistema. Alterações de dados pessoais guardam os valores anteriores e os novos no histórico cadastral. Endereço IP e navegador não são registrados.
