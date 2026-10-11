#!/bin/sh
set -eu

# Credenciais descartáveis usadas somente para interpretar o Compose, sem serviços.
for variable in POSTGRES_PASSWORD KEYCLOAK_POSTGRES_PASSWORD LDAP_ADMIN_PASSWORD LDAP_KEYCLOAK_BIND_PASSWORD KEYCLOAK_BOOTSTRAP_ADMIN_PASSWORD KEYCLOAK_ADMISSION_SERVICE_CLIENT_SECRET; do
    value=$(openssl rand -hex 32)
    export "$variable=$value"
    if [ "${GITHUB_ACTIONS:-false}" = true ]; then
        printf '::add-mask::%s\n' "$value"
    fi
done

export PUBLIC_APP_ORIGIN=https://volsung.example.test
export KEYCLOAK_PUBLIC_URL=https://volsung.example.test/auth
export KEYCLOAK_ADMIN_PUBLIC_ORIGIN=https://keycloakadmin.example.test
export KEYCLOAK_ADMIN_PUBLIC_URL=https://keycloakadmin.example.test/auth
export KEYCLOAK_BOOTSTRAP_ADMIN_USERNAME=ci-admin
export LDAP_DOMAIN=volsung.asgard-cloud.net
export LDAP_ADMIN_UPSTREAM=http://phpldapadmin:80
export LDAP_TOOLS_NETWORK=volsung-config-check
export POSTGRES_IMAGE=postgres:17.8-alpine3.23
export KEYCLOAK_POSTGRES_IMAGE=postgres:17.8-alpine3.23
export GHCR_NAMESPACE=volsung
export IMAGE_TAG=sha-0000000000000000000000000000000000000000
export KEYCLOAK_CONFIG_DIRECTORY
KEYCLOAK_CONFIG_DIRECTORY=$(pwd)

docker compose --env-file /dev/null -f docker-compose.yml config --quiet
docker compose --env-file /dev/null -f docker-compose.production.yml config --quiet
echo "Compose local e de produção: OK"
