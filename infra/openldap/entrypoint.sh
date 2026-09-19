#!/bin/sh
# =============================================================================
#  entrypoint.sh — inicializacao do container OpenLDAP
#
#  Escrito por Claude (Opus 5) em 2026-09-17.
# =============================================================================
#
#  O QUE ESTE SCRIPT FAZ, EM UMA FRASE
#
#  Renderiza o slapd.conf a partir de variaveis de ambiente, verifica se o
#  volume montado ja tem um banco, inicializa o diretorio se estiver vazio, e
#  entrega o processo para o slapd.
#
#  O modelo e o mesmo da imagem oficial do postgres: a inicializacao acontece
#  UMA vez, no primeiro boot com volume vazio, e os scripts de
#  /docker-entrypoint-init.d rodam nesse momento.
#
#  POR QUE #!/bin/sh E NAO #!/bin/bash
#
#  Nada aqui precisa de bash. O script antigo usava arrays e `read -ra`, que
#  sao construcoes de bash; a versao POSIX abaixo roda em qualquer shell e
#  sobrevive a uma troca de imagem base (alpine, debian-slim) sem reescrita.
#
#  POR QUE `set -eu` MAS NAO `set -o pipefail`
#
#  O pipefail faria o pipeline de deteccao de banco vazio abortar quando o
#  slapcat imprime um aviso irrelevante em stderr. Neste script o unico
#  pipeline importante e aquele, e ele trata o proprio status de saida na mao.
# =============================================================================

set -eu

# -----------------------------------------------------------------------------
# Escotilha de saida — precisa ser a PRIMEIRA coisa
# -----------------------------------------------------------------------------
# Permite `docker run <imagem> sh` para depurar sem disparar a inicializacao
# inteira. Fica antes de tudo porque depurar um container que morre no passo 3
# exige justamente poder pular os passos 1 e 2.
#
# A forma `[ "$#" -gt 0 ] && exec "$@"` tambem funcionaria: o POSIX isenta do
# `set -e` os comandos de uma lista AND-OR que nao sejam o ultimo, entao o
# teste falhando nao derruba o script. Mas isso e uma sutileza do padrao, e a
# mesma linha COMO ULTIMA do arquivo faria o script sair com status 1. O `if`
# nao depende de nenhuma dessas regras.
if [ "$#" -gt 0 ]; then
    exec "$@"
fi

# -----------------------------------------------------------------------------
# Constantes
# -----------------------------------------------------------------------------
LDAP_USER="openldap"
LDAP_GROUP="openldap"
LDAP_SHARE_DIR="/usr/local/share/volsung-ldap"
LDAP_INIT_DIR="/docker-entrypoint-init.d"

LDAP_DATA_DIR="${LDAP_DATA_DIR:-/var/lib/ldap}"
LDAP_RUN_DIR="${LDAP_RUN_DIR:-/run/slapd}"

# O slapd.conf renderizado vive em /run (tmpfs), nunca em /etc (pode estar
# montado read-only) e nunca em /var/lib/ldap (e volume: uma configuracao
# velha sobreviveria a uma atualizacao da imagem).
LDAP_CONF="${LDAP_RUN_DIR}/slapd.conf"

# Marcador informativo. NAO e usado para decidir se o banco esta vazio — ver
# a funcao count_entries() para o motivo.
LDAP_SENTINEL="${LDAP_DATA_DIR}/.volsung-initialized"

# -----------------------------------------------------------------------------
# Funcoes auxiliares
# -----------------------------------------------------------------------------
log()  { printf '[entrypoint] %s\n' "$*"; }
warn() { printf '[entrypoint] AVISO: %s\n' "$*" >&2; }
die()  { printf '[entrypoint] ERRO: %s\n' "$*" >&2; exit 1; }

# Aceita as grafias que as pessoas realmente escrevem em .env e compose.
is_true() {
    case "$(printf '%s' "${1:-}" | tr '[:upper:]' '[:lower:]')" in
        1|true|yes|y|on) return 0 ;;
        *)               return 1 ;;
    esac
}

# Executa um comando como o usuario openldap.
#
# Por que nao rodar como root e dar chown depois: se o script abortar no meio
# (set -e) apos o slapadd ter criado data.mdb como root, o PROXIMO boot falha,
# porque ai o slapd roda como openldap e nao consegue abrir o proprio banco.
# O erro aparece um boot depois da causa, o que e horrivel de diagnosticar.
# Rodando como openldap desde o inicio, esse estado simplesmente nao existe.
as_ldap() {
    if [ "$(id -u)" -eq 0 ]; then
        runuser -u "$LDAP_USER" -- "$@"
    else
        "$@"
    fi
}

own_for_slapd() {
    if [ "$(id -u)" -eq 0 ]; then
        chown "${LDAP_USER}:${LDAP_GROUP}" "$@"
    fi
}

# Renderiza um template substituindo APENAS os tokens da lista permitida.
#
# Por que envsubst e nao sed: os valores injetados sao hashes em base64, que
# contem "/", "+" e "=". No sed o "/" colide com o delimitador e o "&" no lado
# direito expande para o trecho casado inteiro — ou seja, a seguranca do sed
# dependeria de auditar cada valor. O envsubst insere o valor literalmente e
# nao o re-analisa, entao nenhum caractere e especial.
#
# A lista explicita tambem evita que um "$" solto dentro do template seja
# interpretado. Cuidado com a contrapartida: variavel listada e NAO definida
# vira string vazia, sem erro. Por isso tudo e validado antes de renderizar.
RENDER_ALLOWLIST='${LDAP_BASE_DN} ${LDAP_ROOTDN} ${LDAP_DC} ${LDAP_DOMAIN} ${LDAP_ORGANIZATION} ${LDAP_ADMIN_CN} ${LDAP_ADMIN_PASSWORD_HASH} ${LDAP_KEYCLOAK_BIND_CN} ${LDAP_KEYCLOAK_BIND_DN} ${LDAP_KEYCLOAK_BIND_PASSWORD_HASH} ${LDAP_SEED_PASSWORD_HASH} ${LDAP_DATA_DIR} ${LDAP_MAXSIZE}'

render() {
    # $1 = template de entrada, $2 = arquivo de saida
    [ -f "$1" ] || die "template nao encontrado: $1"
    # umask em subshell para nao vazar para o resto do script: o arquivo
    # renderizado pode conter hash de senha e nasce 0600.
    ( umask 0077; envsubst "$RENDER_ALLOWLIST" < "$1" > "$2" )
}

# Gera o hash de uma senha.
#
# Os esquemas SHA-2 nao sao nativos: dependem do modulo pw-sha2, que precisa
# ser carregado explicitamente no proprio slappasswd. O {SSHA} padrao nao
# precisa de modulo nenhum e tem salt — e por isso o padrao da imagem.
#
# Usa -s e nao -T: se o slappasswd remove ou nao o \n final da entrada com -T
# varia entre versoes, e um hash silenciosamente errado custa muito mais caro
# que a exposicao momentanea em /proc dentro do namespace do proprio container.
hash_password() {
    case "$LDAP_PASSWORD_SCHEME" in
        '{SHA256}'|'{SSHA256}'|'{SHA384}'|'{SSHA384}'|'{SHA512}'|'{SSHA512}')
            slappasswd -o module-path=/usr/lib/ldap -o module-load=pw-sha2 \
                       -h "$LDAP_PASSWORD_SCHEME" -s "$1"
            ;;
        *)
            slappasswd -h "$LDAP_PASSWORD_SCHEME" -s "$1"
            ;;
    esac
}

# Conta as entradas que existem de fato no banco.
#
# POR QUE NAO TESTAR `[ -f /var/lib/ldap/data.mdb ]`, que seria o obvio:
# o data.mdb e criado por QUALQUER processo que abra o ambiente MDB, inclusive
# um slapcat de leitura ou um slapd que subiu e morreu antes de popular nada.
# A existencia do arquivo prova que o ambiente foi aberto uma vez, nao que ha
# dados. Um container que falhasse no meio da primeira inicializacao pularia a
# inicializacao para sempre e serviria um diretorio vazio, sem nunca dar erro.
#
# POR QUE NAO USAR O ARQUIVO SENTINELA COMO CRITERIO: ele dessincroniza nos
# dois sentidos — volume restaurado de backup sem o sentinela, ou volume
# apagado com a camada da imagem intacta.
#
# Detalhes do pipeline:
#   - O status de saida do slapcat e ignorado de proposito: se um sufixo vazio
#     retorna 0 ou nao varia entre builds do OpenLDAP.
#   - `grep -c` sai com 1 quando a contagem e zero, mas AINDA ASSIM imprime 0.
#     O `|| true` mantem o `set -e` satisfeito e garante um numero sempre.
#   - `^dn:` tambem casa com DNs em base64 (`dn::`), que e o desejado.
count_entries() {
    as_ldap slapcat -f "$LDAP_CONF" -b "$LDAP_BASE_DN" 2>/dev/null \
        | grep -c '^dn:' || true
}

# -----------------------------------------------------------------------------
# 1. Validacao e derivacao dos valores de configuracao
# -----------------------------------------------------------------------------
LDAP_DOMAIN="${LDAP_DOMAIN:-}"
[ -n "$LDAP_DOMAIN" ] || die "LDAP_DOMAIN e obrigatorio (ex.: volsung.asgard-cloud.net)"

# Validar antes de derivar: este valor vai virar um DN, e um DN malformado
# produz um erro do slapd que nao aponta para a variavel de ambiente culpada.
if ! printf '%s' "$LDAP_DOMAIN" | grep -Eq '^[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?(\.[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)+$'; then
    die "LDAP_DOMAIN '$LDAP_DOMAIN' nao e um dominio DNS valido"
fi

# volsung.asgard-cloud.net  ->  dc=volsung,dc=asgard-cloud,dc=net
LDAP_BASE_DN=""
OIFS="$IFS"
IFS='.'
# $LDAP_DOMAIN sem aspas DE PROPOSITO: e o word-splitting por IFS='.' que
# separa os componentes. Com aspas, o laco rodaria uma vez so.
for part in $LDAP_DOMAIN; do
    LDAP_BASE_DN="${LDAP_BASE_DN:+$LDAP_BASE_DN,}dc=$part"
done
IFS="$OIFS"

LDAP_DC="${LDAP_DOMAIN%%.*}"
LDAP_ORGANIZATION="${LDAP_ORGANIZATION:-$LDAP_DC}"
LDAP_ADMIN_CN="${LDAP_ADMIN_CN:-admin}"
LDAP_ROOTDN="cn=${LDAP_ADMIN_CN},${LDAP_BASE_DN}"
LDAP_KEYCLOAK_BIND_CN="${LDAP_KEYCLOAK_BIND_CN:-keycloak-bind}"
LDAP_KEYCLOAK_BIND_DN="cn=${LDAP_KEYCLOAK_BIND_CN},ou=services,${LDAP_BASE_DN}"

# Nao usar ${LDAP_PASSWORD_SCHEME:-{SSHA}} aqui: as chaves do valor colidem com
# as chaves da propria expansao e o resultado sai deformado ("\{SSHA}"), o que
# so apareceria como uma falha do slappasswd no primeiro boot. Com `if` o valor
# fica entre aspas simples e chega intacto.
if [ -z "${LDAP_PASSWORD_SCHEME:-}" ]; then
    LDAP_PASSWORD_SCHEME='{SSHA}'
fi

LDAP_MAXSIZE="${LDAP_MAXSIZE:-1073741824}"
LDAP_LOG_LEVEL="${LDAP_LOG_LEVEL:-256}"
LDAP_URLS="${LDAP_URLS:-ldap:/// ldapi:///}"
LDAP_REINDEX_ON_START="${LDAP_REINDEX_ON_START:-true}"

# A senha pode chegar ja em hash (util quando o segredo e gerenciado fora) ou
# em texto puro. A forma em hash tem precedencia.
if [ -n "${LDAP_ADMIN_PASSWORD_HASH:-}" ]; then
    log "usando LDAP_ADMIN_PASSWORD_HASH fornecido"
elif [ -n "${LDAP_ADMIN_PASSWORD:-}" ]; then
    LDAP_ADMIN_PASSWORD_HASH="$(hash_password "$LDAP_ADMIN_PASSWORD")"
else
    die "defina LDAP_ADMIN_PASSWORD ou LDAP_ADMIN_PASSWORD_HASH"
fi

if [ -n "${LDAP_KEYCLOAK_BIND_PASSWORD_HASH:-}" ]; then
    log "usando LDAP_KEYCLOAK_BIND_PASSWORD_HASH fornecido"
elif [ -n "${LDAP_KEYCLOAK_BIND_PASSWORD:-}" ]; then
    LDAP_KEYCLOAK_BIND_PASSWORD_HASH="$(hash_password "$LDAP_KEYCLOAK_BIND_PASSWORD")"
else
    die "defina LDAP_KEYCLOAK_BIND_PASSWORD ou LDAP_KEYCLOAK_BIND_PASSWORD_HASH"
fi

unset LDAP_ADMIN_PASSWORD LDAP_KEYCLOAK_BIND_PASSWORD

# Placeholder: o dit.ldif.tmpl referencia este token, e uma variavel listada no
# envsubst e nao definida viraria string vazia. Quem preenche de verdade e o
# hook init-dit.sh, e so quando a carga de teste esta habilitada.
LDAP_SEED_PASSWORD_HASH="${LDAP_SEED_PASSWORD_HASH:-}"

# O envsubst le do AMBIENTE, entao tudo que aparece na lista permitida precisa
# estar exportado — nao basta ser variavel de shell.
export LDAP_BASE_DN LDAP_ROOTDN LDAP_DC LDAP_DOMAIN LDAP_ORGANIZATION \
       LDAP_ADMIN_CN LDAP_ADMIN_PASSWORD_HASH LDAP_KEYCLOAK_BIND_CN \
       LDAP_KEYCLOAK_BIND_DN LDAP_KEYCLOAK_BIND_PASSWORD_HASH LDAP_SEED_PASSWORD_HASH \
       LDAP_DATA_DIR LDAP_MAXSIZE

# Nunca registrar a senha, nem em hash.
log "dominio ......: $LDAP_DOMAIN"
log "base DN ......: $LDAP_BASE_DN"
log "rootdn .......: $LDAP_ROOTDN"
log "organizacao ..: $LDAP_ORGANIZATION"
log "esquema senha : $LDAP_PASSWORD_SCHEME"

# -----------------------------------------------------------------------------
# 2. Diretorios
# -----------------------------------------------------------------------------
# O `-p` NAO e opcional. O script antigo usava `mkdir /var/run/slapd` puro:
# no primeiro boot funcionava, e em todo restart o diretorio ja existia, o
# mkdir falhava e o `set -e` matava o container. Um `docker restart` bastava
# para derrubar o servico.
mkdir -p "$LDAP_RUN_DIR" "$LDAP_DATA_DIR"

if [ "$(id -u)" -eq 0 ]; then
    # chown sem -R aqui: o conteudo do volume pode ser grande e so precisa ser
    # percorrido na inicializacao (ver secao 5).
    chown "${LDAP_USER}:${LDAP_GROUP}" "$LDAP_RUN_DIR" "$LDAP_DATA_DIR"
    chmod 0750 "$LDAP_RUN_DIR"
    chmod 0700 "$LDAP_DATA_DIR"
fi

# -----------------------------------------------------------------------------
# 3. Renderizacao do slapd.conf
# -----------------------------------------------------------------------------
# Ordem de resolucao do template:
#   1. LDAP_CONF_TEMPLATE, se apontado explicitamente
#   2. /etc/ldap/slapd.conf, SE for arquivo regular (override do operador via
#      bind mount) — o `-f` importa: se alguem montar um caminho inexistente, o
#      Docker cria um DIRETORIO ali, e `-f` e falso para diretorio, entao o
#      fallback abaixo assume em vez de quebrar com um erro obscuro.
#   3. o template embutido na imagem
if [ -n "${LDAP_CONF_TEMPLATE:-}" ]; then
    conf_template="$LDAP_CONF_TEMPLATE"
elif [ -f /etc/ldap/slapd.conf ]; then
    conf_template="/etc/ldap/slapd.conf"
    log "usando template de configuracao montado em /etc/ldap/slapd.conf"
else
    conf_template="${LDAP_SHARE_DIR}/slapd.conf.tmpl"
fi

render "$conf_template" "$LDAP_CONF"
if [ "$(id -u)" -eq 0 ]; then
    # root:openldap — o slapd le a configuracao como root antes de baixar
    # privilegio, e o slapcat/slapadd rodam como openldap e precisam ler.
    chown "root:${LDAP_GROUP}" "$LDAP_CONF"
    chmod 0640 "$LDAP_CONF"
fi

# Falhar aqui, com mensagem propria, e muito melhor que falhar dentro do slapd.
# Rodar como openldap valida a configuracao E prova que o banco abre com o
# usuario certo, sem criar arquivo nenhum com dono errado.
as_ldap slaptest -Q -u -f "$LDAP_CONF" \
    || die "slapd.conf invalido (renderizado em $LDAP_CONF a partir de $conf_template)"

# -----------------------------------------------------------------------------
# 4. O banco ja tem dados?
# -----------------------------------------------------------------------------
entry_count="$(count_entries)"
log "entradas encontradas em $LDAP_BASE_DN: $entry_count"

# -----------------------------------------------------------------------------
# 5. Inicializacao (somente com banco vazio)
# -----------------------------------------------------------------------------
if [ "$entry_count" -eq 0 ]; then
    log "banco vazio — inicializando diretorio"

    # 5a. Entradas minimas: o sufixo e o cn=admin. Sempre, inclusive em
    #     producao: sem elas nao existe diretorio e nenhum bind funciona.
    bootstrap_ldif="${LDAP_RUN_DIR}/bootstrap.ldif"
    render "${LDAP_SHARE_DIR}/bootstrap.ldif.tmpl" "$bootstrap_ldif"
    own_for_slapd "$bootstrap_ldif"

    # Sem -q de proposito: o -q pula a validacao de schema e adia a construcao
    # dos indices. Em 13 entradas o ganho e imperceptivel, e a falha silenciosa
    # de um banco inconsistente custa caro. Com a validacao ligada, um erro de
    # digitacao no template aparece agora, com mensagem legivel.
    as_ldap slapadd -f "$LDAP_CONF" -b "$LDAP_BASE_DN" -l "$bootstrap_ldif" \
        || die "falha ao carregar as entradas iniciais"

    # Apagar imediatamente: o arquivo contem o hash da senha do admin.
    rm -f "$bootstrap_ldif"
    log "entradas iniciais carregadas ($LDAP_BASE_DN, $LDAP_ROOTDN)"

    # 5b. Hooks de inicializacao, no estilo do /docker-entrypoint-initdb.d do
    #     postgres. E aqui que o init-dit.sh e descoberto e executado.
    if [ -d "$LDAP_INIT_DIR" ]; then
        for hook in "$LDAP_INIT_DIR"/*; do
            # O glob sem correspondencia volta literal; -e filtra esse caso.
            [ -e "$hook" ] || continue
            case "$hook" in
                *.sh)
                    # SOURCE, nao execucao: o hook herda log/die/render/
                    # as_ldap/hash_password e todas as variaveis LDAP_* ja
                    # derivadas, entao nao precisa recalcular o base DN.
                    # Contrato: o hook NAO pode chamar exit (mataria o
                    # entrypoint sem subir o slapd) — deve usar die ou retornar.
                    log "hook: $hook"
                    # shellcheck source=/dev/null
                    . "$hook"
                    ;;
                *.ldif.tmpl)
                    log "hook (template ldif): $hook"
                    rendered="${LDAP_RUN_DIR}/$(basename "$hook" .tmpl)"
                    render "$hook" "$rendered"
                    own_for_slapd "$rendered"
                    as_ldap slapadd -f "$LDAP_CONF" -b "$LDAP_BASE_DN" -l "$rendered" \
                        || die "falha ao carregar $hook"
                    rm -f "$rendered"
                    ;;
                *.ldif)
                    log "hook (ldif): $hook"
                    as_ldap slapadd -f "$LDAP_CONF" -b "$LDAP_BASE_DN" -l "$hook" \
                        || die "falha ao carregar $hook"
                    ;;
                *)
                    log "hook ignorado (extensao desconhecida): $hook"
                    ;;
            esac
        done
    fi

    # 5c. Rede de seguranca: qualquer arquivo que tenha escapado com dono root
    #     e corrigido aqui. So no caminho de inicializacao — assim um banco
    #     grande nunca e percorrido a cada boot.
    if [ "$(id -u)" -eq 0 ]; then
        chown -R "${LDAP_USER}:${LDAP_GROUP}" "$LDAP_DATA_DIR"
    fi

    date -u '+%Y-%m-%dT%H:%M:%SZ' > "$LDAP_SENTINEL" 2>/dev/null || true
    own_for_slapd "$LDAP_SENTINEL" 2>/dev/null || true

    log "inicializacao concluida"
else
    log "banco ja inicializado - pulando inicializacao"

    # Ignorar a flag em silencio e como se perde uma tarde: a pessoa liga
    # LDAP_SEED_ON_INIT, reinicia o container, nao ve usuario nenhum aparecer
    # e vai procurar o problema no lugar errado. A carga so roda em banco
    # vazio; para recarregar, apague o volume.
    if is_true "${LDAP_SEED_ON_INIT:-}"; then
        warn "LDAP_SEED_ON_INIT esta ligado, mas o banco ja tem $entry_count entradas."
        warn "A carga de teste NAO sera aplicada. Para recarregar, remova o volume."
    fi

    # Reindexacao — nao e detalhe de performance, e correcao.
    #
    # Se o slapd.conf declara um `index` que nunca foi construido neste banco,
    # o back-mdb NAO da erro: as buscas naquele atributo passam a devolver
    # resultados INCOMPLETOS. Na pratica, usuarios que existem nao aparecem no
    # ldapsearch. Como este banco pode ter sido criado por uma versao anterior
    # da configuracao, sem os indices, a reconstrucao roda antes de abrir a
    # porta. Em um diretorio deste tamanho leva milissegundos.
    if is_true "$LDAP_REINDEX_ON_START"; then
        log "reconstruindo indices"
        as_ldap slapindex -q -f "$LDAP_CONF" || warn "slapindex falhou; seguindo mesmo assim"
        if [ "$(id -u)" -eq 0 ]; then
            chown -R "${LDAP_USER}:${LDAP_GROUP}" "$LDAP_DATA_DIR"
        fi
    fi
fi

# -----------------------------------------------------------------------------
# 6. Entrega para o slapd
# -----------------------------------------------------------------------------
# `exec` faz o slapd virar PID 1. Isso importa: o slapd instala o proprio
# handler de SIGTERM, entao um `docker stop` vira desligamento limpo, com o
# banco fechado corretamente, em vez de SIGKILL depois do timeout.
#
# O -u/-g baixa o privilegio para openldap. O entrypoint em si roda como root
# porque a porta 389 e privilegiada — nao defina `user:` no compose.
#
# O -d mantem o processo em primeiro plano, que e o que o Docker espera.
# Mesmo com LDAP_LOG_LEVEL=0 o slapd nao vira daemon.
log "iniciando slapd"
exec slapd -u "$LDAP_USER" -g "$LDAP_GROUP" -f "$LDAP_CONF" \
           -h "$LDAP_URLS" -d "$LDAP_LOG_LEVEL"
