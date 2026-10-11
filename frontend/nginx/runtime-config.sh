#!/bin/sh
set -eu

: "${KEYCLOAK_PUBLIC_URL:?KEYCLOAK_PUBLIC_URL precisa estar definido}"
: "${KEYCLOAK_REALM:?KEYCLOAK_REALM precisa estar definido}"
: "${KEYCLOAK_CLIENT_ID:?KEYCLOAK_CLIENT_ID precisa estar definido}"

# Apenas o envsubst deve expandir esta lista de variáveis.
# shellcheck disable=SC2016
envsubst '${KEYCLOAK_PUBLIC_URL} ${KEYCLOAK_REALM} ${KEYCLOAK_CLIENT_ID}' \
  < /usr/share/nginx/runtime-config.json.template \
  > /usr/share/nginx/html/assets/runtime-config.json
