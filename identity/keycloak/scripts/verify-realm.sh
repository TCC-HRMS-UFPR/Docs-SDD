#!/bin/sh
set -eu

realm_file=${1:-identity/keycloak/config/volsung-realm.json}

# Verifica as invariantes declarativas sem iniciar Keycloak ou consultar LDAP.
jq -e '
  .enabled == true and .registrationAllowed == false and
  any(.clients[];
    .clientId == "angular-frontend" and .publicClient == true and
    .standardFlowEnabled == true and .implicitFlowEnabled == false and
    .directAccessGrantsEnabled == false and
    .attributes["pkce.code.challenge.method"] == "S256"
  ) and
  any(.clientScopeMappings.account[];
    .client == "account-console" and
    (.roles | sort) == ["manage-account", "view-groups"]
  ) and
  any(.clientScopeMappings["realm-management"][];
    .client == "hrms-admission-service" and .roles == ["manage-users"]
  )
' "$realm_file" >/dev/null

echo "Configuração de segurança do realm: OK"
