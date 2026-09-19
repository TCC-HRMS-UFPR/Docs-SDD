# Realm `volsung` como código

`config/volsung-realm.json` contém somente a configuração declarativa mínima do realm. Ele não é backup do Keycloak e não pode conter usuários, senhas, IDs gerados, tokens, dados de sessão ou exportações operacionais.

O serviço `keycloak-config-cli` recebe as credenciais de bootstrap e a senha da conta LDAP exclusivamente pelo ambiente. A substituição `$(env:LDAP_BIND_PASSWORD)` é avaliada no container do CLI; não substitua esse trecho por um valor literal.

O cliente `angular-frontend` é público, usa Authorization Code com PKCE S256 e só aceita a origem HTTPS definida em `PUBLIC_APP_ORIGIN`. `spring-backend` é somente a representação da API: não possui redirect URI, fluxo de navegador, service account ou segredo. O audience é acrescentado explicitamente no token emitido para a SPA.

Para repetir a aplicação, com o Keycloak saudável e as variáveis em um arquivo `.env` ignorado:

```sh
docker compose --env-file .env run --rm keycloak-config-cli
```

O comando deve terminar com sucesso em duas execuções consecutivas. Não inclua `--remove-orphans`, `down -v` ou qualquer remoção de volume nesse procedimento.
