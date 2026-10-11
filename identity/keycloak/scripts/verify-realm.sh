#!/bin/sh
set -eu

realm_file=${1:-identity/keycloak/config/volsung-realm.json}

# Verifica as invariantes declarativas sem iniciar Keycloak ou consultar LDAP.
jq -e '
  .enabled == true and .registrationAllowed == false and
  .resetPasswordAllowed == true and .actionTokenGeneratedByUserLifespan == 600 and
  .emailTheme == "volsung" and .smtpServer.host == "smtp.resend.com" and
  .smtpServer.port == "465" and .smtpServer.ssl == "true" and
  .smtpServer.auth == "true" and .smtpServer.user == "resend" and
  .smtpServer.password == "$(env:RESEND_API_KEY)" and
  (.passwordPolicy | contains("length(12)") and contains("passwordHistory(5)")) and
  any(.requiredActions[]; .alias == "delete_credential" and .enabled == true and .defaultAction == false) and
  any(.components["org.keycloak.storage.UserStorageProvider"][];
    .providerId == "ldap" and .config.validatePasswordPolicy == ["true"] and
    .config.usePasswordModifyExtendedOp == ["true"] and .config.editMode == ["WRITABLE"]
  ) and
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
