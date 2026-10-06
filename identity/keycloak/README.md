# Realm `volsung` como código

`config/volsung-realm.json` contém somente a configuração declarativa mínima do realm. Ele não é backup do Keycloak e não contém usuários de negócio, senhas, IDs gerados, tokens, dados de sessão ou exportações operacionais. A única exceção é a atribuição declarativa de papel à service account criada automaticamente para o cliente técnico de admissão.

O serviço `keycloak-config-cli` recebe as credenciais de bootstrap e a senha da conta LDAP exclusivamente pelo ambiente. A substituição `$(env:LDAP_BIND_PASSWORD)` é avaliada no container do CLI; não substitua esse trecho por um valor literal.

O cliente `angular-frontend` é público, usa Authorization Code com PKCE S256 e só aceita a origem HTTPS definida em `PUBLIC_APP_ORIGIN`. `spring-backend` é somente a representação da API: não possui redirect URI, fluxo de navegador, service account ou segredo. O audience é acrescentado explicitamente no token emitido para a SPA.

`hrms-admission-service` é o cliente confidencial usado somente pelo backend na efetivação. Seu segredo vem de `KEYCLOAK_ADMISSION_SERVICE_CLIENT_SECRET`; a service account recebe apenas `realm-management.manage-users`, suficiente para criar/remover a identidade, configurar senha temporária e associar o grupo de perfil. Como o `keycloak-config-cli` não aceita o campo de exportação `serviceAccountClientRoles`, o papel é declarado para o usuário técnico já criado pelo Keycloak, `service-account-hrms-admission-service`. Ela não recebe credenciais LDAP nem papéis de administração do realm.

O login apresentado ao colaborador é o e-mail pessoal único informado na admissão. O atributo técnico `uid` continua sendo o RDN e identificador interno do diretório; CPF e matrícula não são credenciais de login. O provisionamento cria a identidade pelo Keycloak, com `uid` técnico no formato `colaborador-{id}` e `mail` único no OpenLDAP.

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

## Temas, senha, TOTP e passkeys

O realm tem dois temas com responsabilidades distintas:

- `loginTheme=volsung` é o tema Keycloakify/Angular em `theme/`. Ele cobre
  login, erros, recuperação e atualização de senha, ações obrigatórias e telas
  de TOTP.
- `accountTheme=volsung` é o tema-filho estático em `account-theme/volsung`,
  com `parent=keycloak.v3`. Ele aplica logotipo, cores, foco e tipografia
  Volsung ao **Keycloak Account Console v3**, sem substituir suas páginas ou a
  gestão nativa de credenciais.

Essa separação é intencional. O Account Console é a interface oficial de
autosserviço para senha, aplicativo autenticador, passkeys/WebAuthn e demais
métodos habilitados. Um Account Theme Angular multi-página do Keycloakify não é
usado aqui porque não cobre a gestão moderna de credenciais WebAuthn do console
v3. O Admin Console e e-mails do Keycloak continuam sem personalização Volsung.

A aplicação direciona usuários autenticados para
`/realms/volsung/account/`. As ações `CONFIGURE_TOTP`, `webauthn-register` e
`webauthn-register-passwordless` estão habilitadas, mas não são obrigatórias
por padrão. O colaborador pode registrar o aplicativo autenticador e passkeys
na área **Assinatura/Segurança** do console, conforme os recursos do navegador
e do dispositivo.

O Browser Flow `volsung-browser` preserva SSO por cookie e provedores de
identidade antes de pedir a identificação. Para o login local, o fluxo é:

1. O colaborador informa sua identificação; no uso normal, o e-mail pessoal
   cadastrado na admissão é a credencial apresentada.
2. A **senha** é o caminho padrão.
3. Se aquele usuário já configurou TOTP, o Keycloak solicita o código do
   autenticador depois da senha. Quem não configurou TOTP não recebe esse
   desafio.
4. Uma passkey passwordless já registrada é alternativa ao caminho de senha;
   ela não é obrigatória nem substitui automaticamente a senha.

O TOTP é o segundo fator do ramo de senha. A passkey é outro autenticador forte
e passwordless; uma política que exija TOTP adicionalmente à passkey deve ser
desenhada e testada como uma política de realm separada, antes de ser imposta.

As fontes de login ficam em `theme/` como um subprojeto Angular isolado. O
Keycloakify gera um JAR, e o `Dockerfile` o incorpora em
`/opt/keycloak/providers/volsung-keycloak-theme.jar`. No mesmo build, o tema de
conta estático é copiado para `/opt/keycloak/themes/volsung/account`. A imagem
é a única forma de entrega dos temas: não monte JARs nem diretórios de tema ou
providers graváveis na VPS.

Para validar a imagem localmente, com Docker disponível:

```sh
docker build -t volsung-keycloak:local identity/keycloak
```

`loginTheme`, `accountTheme` e o Browser Flow são declarados em
`config/volsung-realm.json`. Em ambiente novo, o `keycloak-config-cli` os
aplica depois que o Keycloak saudável já carregou os temas. Alterações manuais
posteriores de tema ou flow devem ser tratadas como mudança de infraestrutura e
revertidas explicitamente; uma reimportação idempotente não é mecanismo de
rollback de estado administrativo.

O rollback é feito restaurando a tag SHA anterior da imagem e vinculando de
volta o tema/flow anterior, sem remover volumes ou credenciais. O teste de
senha + TOTP pode ser automatizado em uma pilha descartável. Já o aceite de
passkey precisa também de teste manual em homologação, por HTTPS, com
Chrome/Edge/Safari e uma passkey real do sistema operacional ou chave de
segurança; um cliente HTTP não implementa WebAuthn/FIDO2.
