#!/bin/sh
set -eu

frontend_image=${1:?informe a imagem frontend a validar}
test_network="volsung-nginx-frame-test-$$"
test_upstream="volsung-nginx-upstream-$$"
test_frontend="volsung-nginx-frontend-$$"

cleanup() {
    docker rm -f "$test_frontend" "$test_upstream" >/dev/null 2>&1 || true
    docker network rm "$test_network" >/dev/null 2>&1 || true
}
trap cleanup EXIT INT TERM

docker network create "$test_network" >/dev/null
docker run -d --rm \
    --name "$test_upstream" \
    --network "$test_network" \
    --network-alias keycloak \
    --network-alias backend \
    -v "$(pwd)/frontend/nginx/test/upstream.conf:/etc/nginx/conf.d/default.conf:ro" \
    nginx:1.31.3-alpine3.24 >/dev/null

docker run -d --rm \
    --name "$test_frontend" \
    --network "$test_network" \
    -e KEYCLOAK_PUBLIC_URL=https://volsung.example.test/auth \
    -e KEYCLOAK_ADMIN_PUBLIC_ORIGIN=https://keycloakadmin.example.test \
    -e KEYCLOAK_REALM=volsung \
    -e KEYCLOAK_CLIENT_ID=angular-frontend \
    -e LDAP_ADMIN_UPSTREAM=http://phpldapadmin:8080 \
    "$frontend_image" >/dev/null

for _ in $(seq 1 20); do
    if docker exec "$test_frontend" wget -q -O /dev/null http://127.0.0.1:8080/health; then
        break
    fi
    sleep 1
done
docker exec "$test_frontend" wget -q -O /dev/null http://127.0.0.1:8080/health \
    || { docker logs "$test_frontend"; exit 1; }

headers_for() {
    docker exec "$test_frontend" wget -S -O /dev/null "http://127.0.0.1:8080$1" 2>&1 || true
}

spa_headers=$(headers_for /)
spa_csp=$(printf '%s\n' "$spa_headers" | sed -n "s/.*Content-Security-Policy: \(.*\)/\1/p" | head -n 1)
printf '%s\n' "$spa_csp" | grep -Eq "script-src 'self' 'nonce-[A-Za-z0-9]+' https://static\.cloudflareinsights\.com" \
    || { echo "CSP da SPA nao tem nonce e origem minima do Web Analytics" >&2; exit 1; }
printf '%s\n' "$spa_csp" | grep -F "connect-src 'self' https://viacep.com.br" >/dev/null \
    || { echo "CSP da SPA não liberou exclusivamente a origem do ViaCEP" >&2; exit 1; }

second_spa_headers=$(headers_for /)
second_spa_csp=$(printf '%s\n' "$second_spa_headers" | sed -n "s/.*Content-Security-Policy: \(.*\)/\1/p" | head -n 1)
spa_nonce=$(printf '%s\n' "$spa_csp" | sed -n "s/.*'nonce-\([A-Za-z0-9]*\)'.*/\1/p")
second_spa_nonce=$(printf '%s\n' "$second_spa_csp" | sed -n "s/.*'nonce-\([A-Za-z0-9]*\)'.*/\1/p")
test -n "$spa_nonce" && test -n "$second_spa_nonce" && test "$spa_nonce" != "$second_spa_nonce" \
    || { echo "nonce CSP da SPA nao variou por resposta" >&2; exit 1; }

printf '%s\n' "$spa_headers" | grep -qi 'Cache-Control: no-cache' \
    || { echo "index.html da SPA sem Cache-Control: no-cache" >&2; exit 1; }
printf '%s\n' "$(headers_for /gestor-rh/auditoria)" | grep -Eq 'HTTP/[0-9.]+ 200' \
    || { echo "rota da SPA deixou de cair no index.html" >&2; exit 1; }
printf '%s\n' "$(headers_for /chunk-INEXISTENTE.js)" | grep -Eq 'HTTP/[0-9.]+ 404' \
    || { echo "arquivo estatico inexistente nao respondeu 404" >&2; exit 1; }
printf '%s\n' "$(headers_for /auth/resources/volsung/script.js)" | grep -Eq 'HTTP/[0-9.]+ 204' \
    || { echo "arquivo .js do Keycloak deixou de ser encaminhado ao Keycloak" >&2; exit 1; }

assert_frameable_keycloak_document() {
    document_path=$1
    document_name=$2
    document_headers=$(headers_for "$document_path")

    printf '%s\n' "$document_headers" | grep -F "Content-Security-Policy: default-src 'none'; script-src 'unsafe-inline'; connect-src 'self'; base-uri 'none'; form-action 'none'; frame-ancestors 'self' https://keycloakadmin.example.test" >/dev/null \
        || { echo "CSP restrita ausente em $document_name" >&2; exit 1; }
    if printf '%s\n' "$document_headers" | grep -qi 'X-Frame-Options:'; then
        echo "$document_name ainda recebeu X-Frame-Options" >&2
        exit 1
    fi
}

assert_frameable_keycloak_document \
    /auth/realms/master/protocol/openid-connect/3p-cookies/step1.html \
    'iframe de cookies'
assert_frameable_keycloak_document \
    /auth/realms/master/protocol/openid-connect/login-status-iframe.html \
    'iframe de status de login'

oidc_headers=$(headers_for /auth/realms/master/.well-known/openid-configuration)
printf '%s\n' "$oidc_headers" | grep -qi 'X-Frame-Options: SAMEORIGIN' \
    || { echo "rota OIDC comum perdeu protecao anti-framing" >&2; exit 1; }
if printf '%s\n' "$oidc_headers" | grep -F "default-src 'self'; connect-src 'self';" >/dev/null; then
    echo "CSP da SPA foi anexada indevidamente a uma resposta do Keycloak" >&2
    exit 1
fi

admin_headers=$(headers_for /auth/admin/master/console/)
printf '%s\n' "$admin_headers" | grep -Eq 'HTTP/[0-9.]+ 404' \
    || { echo "Admin REST/UI ficou acessivel pela origem publica" >&2; exit 1; }

echo "proteção de framing do Keycloak: OK"
