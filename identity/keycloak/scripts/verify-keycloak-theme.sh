#!/bin/sh
set -eu

theme_jar=${1:?informe o caminho do JAR do tema}

test -f "$theme_jar"

entries=$(jar tf "$theme_jar")

printf '%s\n' "$entries" | grep -Fx 'META-INF/keycloak-themes.json' > /dev/null
printf '%s\n' "$entries" | grep -Eq '^theme/volsung/login/'
printf '%s\n' "$entries" | grep -Eq '^theme/volsung/login/resources/.+\.css$'

echo "tema Keycloak Volsung: OK"
