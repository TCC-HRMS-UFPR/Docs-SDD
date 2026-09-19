#!/bin/sh
set -eu

: "${LDAP_DOMAIN:?LDAP_DOMAIN nao definida}"

base_dn=$(printf '%s' "$LDAP_DOMAIN" \
    | awk -F. '{for (i = 1; i <= NF; i++) printf "%sdc=%s", (i > 1 ? "," : ""), $i}')

exec ldapsearch -x -LLL \
    -H "ldap://127.0.0.1:${LDAP_PORT:-389}/" \
    -b "$base_dn" \
    -s base \
    dn > /dev/null
