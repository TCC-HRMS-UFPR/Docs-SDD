#!/bin/sh
set -eu

index_file=${1:?informe o index.html gerado pelo build Angular}

test -f "$index_file" || { echo "index.html nao encontrado: $index_file" >&2; exit 1; }

if grep -Ein '<style[[:space:]>]|[[:space:]]on(load|error)=' "$index_file"; then
    echo "o HTML de producao contem CSS ou manipulador inline bloqueado pela CSP" >&2
    exit 1
fi

grep -Eq '<link[^>]+rel="stylesheet"' "$index_file" \
    || { echo "stylesheet externo ausente do HTML de producao" >&2; exit 1; }

echo "HTML Angular compativel com CSP: OK"
