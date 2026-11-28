# APÊNDICE B - REQUISITOS FUNCIONAIS POR PERFIL

| Perfil | Escopo funcional |
| --- | --- |
| FUNCIONARIO | Acesso à própria conta, página inicial, organograma e próprios holerites publicados |
| GESTOR | Funções do funcionário e consulta de equipe sob departamentos de sua responsabilidade |
| FUNCIONARIO_RH | Funções do funcionário e admissões, cadastro de ativos, entradas e processamento operacional |
| GESTOR_RH | Acumula gestão de equipe e funções de RH; administra motor, estrutura, competências, auditoria e permissões delegáveis |
| ADMIN | Perfil técnico de identidade; não equivale a acesso às funções de RH |

Os papéis do Keycloak são convertidos para autoridades Spring. O Gestor de RH pode delegar ou revogar GESTOR e FUNCIONARIO_RH em contas elegíveis, mas não alterar a própria conta, um GESTOR_RH ou ADMIN. Mudanças revogam sessões e geram auditoria. Dados salariais e alterações de cargo/departamento são reservados ao Gestor de RH nas regras de serviço.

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

**RF005 – Gerenciar a segurança da conta**
Descrição: o usuário altera a própria senha e configura a autenticação em dois fatores, por aplicativo autenticador, e o acesso por chave de acesso (passkey).

**RF006 – Consultar organograma**
Descrição: o usuário consulta a estrutura de departamentos da empresa e as informações institucionais de qualquer colaborador presente no organograma (nome, cargo, departamento, centro de custo, estabelecimento, empresa e foto). Dados pessoais e salariais não aparecem.

**RF007 – Consultar holerites**
Descrição: o funcionário lista as competências da folha já publicadas e vê o holerite de cada uma, com proventos, descontos, informativos e valor líquido. O PDF é gerado pela impressão do navegador.

## Perfil: Gestor – herda de Funcionário

**RF008 – Pesquisar subordinados**
Descrição: o gestor consulta os colaboradores dos departamentos sob sua responsabilidade, incluindo os departamentos subordinados a eles, com dados institucionais.

## Perfil: Funcionário de RH – herda de Funcionário

**RF009 – Admissão de funcionário**
Descrição: o RH cadastra o novo funcionário em etapas: dados pessoais, dependentes, documentos, contrato e revisão. A efetivação gera a matrícula, cria a conta de acesso e envia a senha temporária por e-mail.

**RF010 – Edição cadastral e contratual de funcionário**
Descrição: O RH altera dados pessoais, dependentes e a foto de funcionários ativos, com histórico das alterações, e registra alterações contratuais com data de vigência. Cargo, departamento e remuneração só podem ser alterados pelo Gestor de RH.

**RF011 – Importação de eventos de jornada**
Descrição: o RH envia, para uma competência aberta, um arquivo CSV com uma linha por matrícula e uma coluna por entrada do motor de cálculo (horas extras, faltas, horas trabalhadas etc.). O arquivo é conferido antes do envio, com os erros indicados por linha, e o cálculo da folha começa assim que ele é aceito.

**RF012 – Configuração da folha do contrato**
Descrição: o RH informa os valores do contrato usados pelo motor (por exemplo, dependentes para o IRRF, horas mensais e percentual de insalubridade) e associa cálculos específicos ao contrato. A tela aponta os valores ainda não preenchidos. Alterações não mudam folhas já calculadas.

**RF013 – Processamento da folha mensal**
Descrição: a cada envio de eventos de jornada, o motor calcula a folha de todos os contratos do arquivo a partir das variáveis e fórmulas configuradas, como salário mensal, proporcional aos dias trabalhados ou por hora, adicionais, repouso semanal remunerado, descontos e tributos (INSS, IRRF e FGTS). O RH revisa as folhas calculadas. O envio mais recente passa a valer para a competência, e o Gestor de RH pode escolher outro envio já calculado.

**RF014 – Consultar assistente de RH**
Descrição: o RH faz perguntas sobre a configuração da folha e pede sugestões de fórmulas a um assistente de inteligência artificial. As sugestões são validadas pelo motor de cálculo e não alteram dados do sistema; a inclusão de uma fórmula continua dependendo do RF015.

## Perfil: Gestor de RH – herda de Gestor e de Funcionário de RH

**RF015 – Configuração do motor de cálculo**
Descrição: o Gestor de RH cadastra e altera as variáveis do cálculo (entradas do mês, valores do contrato e cálculos) e suas fórmulas. Rubrica é a variável marcada como provento, desconto ou informativo, e aparece no holerite. Faixas como as tabelas de INSS e IRRF são editadas em forma de tabela. As incidências tributárias são expressas nas fórmulas das bases de cálculo.

**RF016 – Cadastro de estruturas organizacionais**
Descrição: permite gerenciar empresa, estabelecimentos, departamentos e jornadas de trabalho.

**RF017 – Cadastro de cargos**
Descrição: permite gerenciar o catálogo de cargos da empresa, com título, Classificação Brasileira de Ocupações (CBO) e faixa salarial. O cargo não define os perfis de acesso do colaborador.

**RF018 – Fechar e publicar a folha de pagamento**
Descrição: o Gestor de RH fecha a competência calculada, o que bloqueia novos envios de eventos de jornada. Em um segundo passo, publica a competência, e os holerites passam a aparecer para os funcionários. A publicação pode ser desfeita.

**RF019 – Reabrir folha de pagamento**
Descrição: o Gestor de RH reabre uma competência fechada para correções. A reabertura exige uma justificativa de 20 a 500 caracteres, registrada na trilha de auditoria.

**RF020 – Gerenciar permissões de acesso**
Descrição: o Gestor de RH consulta os perfis de acesso de um colaborador ativo e atribui ou retira os perfis de Gestor e de Funcionário de RH. Não altera a própria conta nem contas de Gestor de RH ou de Administrador. Cada alteração encerra as sessões do colaborador e é registrada na auditoria.

---

# APÊNDICE C - REQUISITOS NÃO FUNCIONAIS

**RNF001 - Acessibilidade Web**
Descrição: O sistema deve ser operado totalmente pelo navegador e ter interface responsiva, com rótulos, navegação por teclado e mensagens de erro compreensíveis.

**RNF002 - Segurança e Privacidade (LGPD)**
Descrição: O controle de acesso é feito no servidor, por perfil e pelo escopo do recurso. Cada tela mostra só os dados pessoais necessários à sua finalidade, e o funcionário vê apenas as próprias folhas, identificado pelo token e nunca por um identificador enviado pela tela.

**RNF003 - Auditabilidade de Registros**
Descrição: O sistema registra as operações críticas (início, cancelamento e efetivação da admissão, alterações de dados pessoais, dependentes, contrato e foto, envio e download de documentos, configuração da folha e do motor de cálculo, envios de eventos, cálculos e falhas de cálculo, abertura, exclusão, fechamento, reabertura, publicação e despublicação da competência, escolha do envio utilizado e mudanças de perfil) com a conta que as fez, a ação, o registro afetado, a data e a hora e, quando a operação exige, a justificativa. O Gestor de RH consulta a trilha pelo sistema. Alterações de dados pessoais guardam os valores anteriores e os novos no histórico cadastral. Os cadastros de empresa, estabelecimentos, departamentos, cargos e jornadas não geram registros de auditoria. Endereço IP e navegador não são registrados.
