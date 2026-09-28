# Realm `volsung` como código

`config/volsung-realm.json` contém somente a configuração declarativa mínima do realm. Ele não é backup do Keycloak e não contém usuários de negócio, senhas, IDs gerados, tokens, dados de sessão ou exportações operacionais. A única exceção é a atribuição declarativa de papel à service account criada automaticamente para o cliente técnico de admissão.

O serviço `keycloak-config-cli` recebe as credenciais de bootstrap e a senha da conta LDAP exclusivamente pelo ambiente. A substituição `$(env:LDAP_BIND_PASSWORD)` é avaliada no container do CLI; não substitua esse trecho por um valor literal.

O cliente `angular-frontend` é público, usa Authorization Code com PKCE S256 e só aceita a origem HTTPS definida em `PUBLIC_APP_ORIGIN`. `spring-backend` é somente a representação da API: não possui redirect URI, fluxo de navegador, service account ou segredo. O audience é acrescentado explicitamente no token emitido para a SPA.

`hrms-admission-service` é o cliente confidencial usado somente pelo backend na efetivação. Seu segredo vem de `KEYCLOAK_ADMISSION_SERVICE_CLIENT_SECRET`; a service account recebe apenas `realm-management.manage-users`, suficiente para criar/remover a identidade, configurar senha temporária e associar o grupo de perfil. Como o `keycloak-config-cli` não aceita o campo de exportação `serviceAccountClientRoles`, o papel é declarado para o usuário técnico já criado pelo Keycloak, `service-account-hrms-admission-service`. Ela não recebe credenciais LDAP nem papéis de administração do realm.

O login apresentado ao colaborador é o e-mail corporativo único. O atributo técnico `uid` continua sendo o RDN e identificador interno do diretório; CPF e matrícula não são credenciais de login. O provisionamento cria a identidade pelo Keycloak, com `uid` técnico no formato `colaborador-{id}` e `mail` único no OpenLDAP.

Os grupos LDAP são planos e representam apenas o perfil de acesso. A herança é declarada nos papéis efetivos do cliente `spring-backend`: `GESTOR` inclui `FUNCIONARIO`, `FUNCIONARIO_RH` inclui `FUNCIONARIO` e `GESTOR_RH` acumula os três. A relação entre gestor e equipe **não** fica no LDAP: ela é a árvore de departamentos no PostgreSQL.

`syncRegistrations` permite a escrita controlada Keycloak → LDAP. A conta técnica só pode criar/atualizar a identidade mínima, alterar senha e incluir/remover membros dos cinco grupos pré-criados; ela não pode ler hashes de senha, alterar a estrutura do diretório nem criar perfis arbitrários.

### Diretório já existente: grupos de perfil

Uma instalação nova já cria `ou=roles` com `FUNCIONARIO`, `GESTOR`, `FUNCIONARIO_RH`, `GESTOR_RH` e `ADMIN`. Se o volume LDAP foi inicializado antes desta versão, crie esses cinco grupos uma única vez pelo phpLDAPadmin, autenticando-se como administrador do diretório:

1. Abra `ou=roles` dentro do DN-base do ambiente e escolha **Create new entry here**.
2. Selecione o objeto `groupOfNames`, preencha `cn` com um dos nomes acima e mantenha o grupo dentro de `ou=roles`.
3. Em `member`, informe o DN técnico do bind do Keycloak (`cn=keycloak-bind,ou=services,<DN-base>`). Esse membro é estrutural e não recebe papel na aplicação, pois não está em `ou=users`.

Para repetir a aplicação, com o Keycloak saudável e as variáveis em um arquivo `.env` ignorado:

```sh
docker compose --env-file .env run --rm keycloak-config-cli
```

O comando deve terminar com sucesso em duas execuções consecutivas. Não inclua `--remove-orphans`, `down -v` ou qualquer remoção de volume nesse procedimento.

## Tema de autenticação

O tema `volsung` personaliza exclusivamente as páginas do tipo `login`: login,
erros, recuperação e atualização de senha, ações obrigatórias e fluxos TOTP/2FA.
Ele não altera o Admin Console, o Account Console ou os e-mails.

As fontes ficam em `theme/` como um subprojeto Angular isolado. O Keycloakify
gera um JAR, e o `Dockerfile` o incorpora em
`/opt/keycloak/providers/volsung-keycloak-theme.jar` durante o build da imagem
`volsung-keycloak`. A imagem é a única forma de entrega do tema: não monte um
JAR ou diretório de providers gravável na VPS.

Para validar a imagem localmente, com Docker disponível:

```sh
docker build -t volsung-keycloak:local identity/keycloak
```

O `loginTheme` é declarado em `config/volsung-realm.json` e aplicado pelo
`keycloak-config-cli` depois que o Keycloak saudável já carregou o provider.
O rollback é feito com a tag SHA anterior da imagem, sem remover volumes ou
alterar dados/credenciais.
