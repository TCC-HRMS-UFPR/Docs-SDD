#!/bin/sh
# =============================================================================
#  healthcheck.sh — sonda de saude do container OpenLDAP
#
#  Escrito por Claude (Opus 5) em 2026-09-17.
#  Usado pela diretiva HEALTHCHECK do Dockerfile.
# =============================================================================
#
#  O QUE ESTA SONDA PROVA
#
#  Uma busca de escopo `base` no sufixo do diretorio. Se ela retorna, entao:
#
#    1. o slapd esta de pe e aceitando conexoes TCP na 389;
#    2. o banco mdb abriu (um banco corrompido falha aqui);
#    3. a entrada do sufixo existe de fato — ou seja, a inicializacao rodou.
#
#  Um simples teste de porta aberta provaria so o item 1. E justamente o modo
#  de falha mais comum desta imagem — subir, aceitar conexao e servir um
#  diretorio vazio porque a carga inicial nao aconteceu — passaria despercebido.
#
#  POR QUE NAO PRECISA DE CREDENCIAL
#
#  O -x faz bind anonimo. A segunda regra de ACL do slapd.conf
#  (`access to * by * read`) permite que um anonimo leia o DN do sufixo. Os
#  hashes de senha continuam bloqueados pela primeira regra.
#
#  Se um dia a ACL for endurecida (por exemplo `by users read`), esta sonda
#  para de funcionar e vai precisar de um bind. E um efeito colateral facil de
#  esquecer, entao fica registrado aqui.
#
#  POR QUE TCP E NAO O SOCKET ldapi://
#
#  O ldapi:// e um socket unix e nao passa pela pilha de rede. Os clientes
#  reais (o backend Spring) chegam por TCP, entao a sonda usa o mesmo caminho
#  que eles. Um slapd que abriu o socket mas nao a porta seria reportado como
#  saudavel, e nao e.
# =============================================================================

set -eu

# LDAP_DOMAIN e obrigatoria na imagem, mas o healthcheck roda em um processo
# separado do entrypoint e nao herda nada dele — so o ambiente do container.
# O `:?` transforma a ausencia em erro com mensagem, em vez de montar um DN
# vazio e reportar "unhealthy" por um motivo que nao e o verdadeiro.
: "${LDAP_DOMAIN:?LDAP_DOMAIN nao definida}"

# volsung.asgard-cloud.net  ->  dc=volsung,dc=asgard-cloud,dc=net
#
# Esta derivacao repete a do entrypoint.sh de proposito. Este script roda
# sozinho, sem acesso as funcoes de la, e importar aquele arquivo executaria a
# inicializacao inteira a cada 15 segundos. Duplicar tres linhas de awk e o
# menor dos males — mas se a regra mudar la, precisa mudar aqui tambem.
base_dn=$(printf '%s' "$LDAP_DOMAIN" \
    | awk -F. '{for (i = 1; i <= NF; i++) printf "%sdc=%s", (i > 1 ? "," : ""), $i}')

# -LLL suprime comentarios e a versao do LDIF; pedimos so o atributo `dn`.
# A saida nao interessa, so o status de saida.
exec ldapsearch -x -LLL \
    -H "ldap://127.0.0.1:${LDAP_PORT:-389}/" \
    -b "$base_dn" \
    -s base \
    dn > /dev/null
