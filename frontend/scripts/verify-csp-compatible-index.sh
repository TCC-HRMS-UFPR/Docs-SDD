#!/bin/sh
set -eu

html_file=${1:?informe o HTML gerado pelo build Angular}

test -f "$html_file" || { echo "HTML nao encontrado: $html_file" >&2; exit 1; }

if grep -Ein '<style[[:space:]>]|[[:space:]]on(load|error)=' "$html_file"; then
    echo "o HTML de producao contem CSS ou manipulador inline bloqueado pela CSP" >&2
    exit 1
fi

if grep -Ein '<script[[:space:]]*>' "$html_file"; then
    echo "o HTML de producao contem script inline bloqueado pela CSP" >&2
    exit 1
fi

grep -Eq '<link[^>]+rel="stylesheet"' "$html_file" \
    || { echo "stylesheet externo ausente do HTML de producao" >&2; exit 1; }

echo "HTML Angular compativel com CSP: OK"
