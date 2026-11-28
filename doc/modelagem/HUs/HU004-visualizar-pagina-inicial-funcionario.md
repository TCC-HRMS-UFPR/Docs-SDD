# HU004 – Visualizar Página Inicial Funcionário

**Requisito:** RF004

**SENDO** Usuário autenticado
**QUERO** Acessar a página inicial do sistema
**PARA** Chegar rapidamente às funções que meu perfil pode usar

**TELA:** imagem na especificação técnica.

**CRITÉRIOS DE ACEITAÇÃO:**

**Critério 1** Renderizar opções conforme perfil
**Regra** Ler autoridades do token OIDC; funcionário vê funções gerais, gestor também as de gestão e RH as operações e funções gerenciais conforme perfil.

**Critério 2** Encerrar sessão
**Regra** Sair aciona logout do Keycloak e retorna ao login (HU001). A troca temporária (HU005) ocorre antes de chegar à página.
