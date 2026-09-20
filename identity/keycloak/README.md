# Realm `volsung` como código

`config/volsung-realm.json` contém somente a configuração declarativa mínima do realm. Ele não é backup do Keycloak e não pode conter usuários, senhas, IDs gerados, tokens, dados de sessão ou exportações operacionais.

O serviço `keycloak-config-cli` recebe as credenciais de bootstrap e a senha da conta LDAP exclusivamente pelo ambiente. A substituição `$(env:LDAP_BIND_PASSWORD)` é avaliada no container do CLI; não substitua esse trecho por um valor literal.

O cliente `angular-frontend` é público, usa Authorization Code com PKCE S256 e só aceita a origem HTTPS definida em `PUBLIC_APP_ORIGIN`. `spring-backend` é somente a representação da API: não possui redirect URI, fluxo de navegador, service account ou segredo. O audience é acrescentado explicitamente no token emitido para a SPA.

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
