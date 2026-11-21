#!/bin/sh
set -eu

if [ "$#" -gt 0 ]; then
    exec "$@"
fi

LDAP_USER="openldap"
LDAP_GROUP="openldap"
LDAP_SHARE_DIR="/usr/local/share/volsung-ldap"
LDAP_INIT_DIR="/docker-entrypoint-init.d"
LDAP_DATA_DIR="${LDAP_DATA_DIR:-/var/lib/ldap}"
LDAP_RUN_DIR="${LDAP_RUN_DIR:-/run/slapd}"
LDAP_CONF="${LDAP_RUN_DIR}/slapd.conf"
LDAP_SENTINEL="${LDAP_DATA_DIR}/.volsung-initialized"

log()  { printf '[entrypoint] %s\n' "$*"; }
warn() { printf '[entrypoint] AVISO: %s\n' "$*" >&2; }
die()  { printf '[entrypoint] ERRO: %s\n' "$*" >&2; exit 1; }

is_true() {
    case "$(printf '%s' "${1:-}" | tr '[:upper:]' '[:lower:]')" in
        1|true|yes|y|on) return 0 ;;
        *)               return 1 ;;
    esac
}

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

# A lista preserva os nomes das variáveis para o envsubst.
# shellcheck disable=SC2016
RENDER_ALLOWLIST='${LDAP_BASE_DN} ${LDAP_ROOTDN} ${LDAP_DC} ${LDAP_DOMAIN} ${LDAP_ORGANIZATION} ${LDAP_ADMIN_CN} ${LDAP_ADMIN_PASSWORD_HASH} ${LDAP_KEYCLOAK_BIND_CN} ${LDAP_KEYCLOAK_BIND_DN} ${LDAP_KEYCLOAK_BIND_PASSWORD_HASH} ${LDAP_SEED_PASSWORD_HASH} ${LDAP_SEED_ROLE_MEMBER_FUNCIONARIO} ${LDAP_SEED_ROLE_MEMBER_GESTOR} ${LDAP_SEED_ROLE_MEMBER_FUNCIONARIO_RH} ${LDAP_SEED_ROLE_MEMBER_GESTOR_RH} ${LDAP_SEED_ROLE_MEMBER_ADMIN} ${LDAP_DATA_DIR} ${LDAP_MAXSIZE}'

render() {
    [ -f "$1" ] || die "template nao encontrado: $1"
    ( umask 0077; envsubst "$RENDER_ALLOWLIST" < "$1" > "$2" )
}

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

count_entries() {
    as_ldap slapcat -f "$LDAP_CONF" -b "$LDAP_BASE_DN" 2>/dev/null \
        | grep -c '^dn:' || true
}

LDAP_DOMAIN="${LDAP_DOMAIN:-}"
[ -n "$LDAP_DOMAIN" ] || die "LDAP_DOMAIN e obrigatorio (ex.: volsung.asgard-cloud.net)"

if ! printf '%s' "$LDAP_DOMAIN" | grep -Eq '^[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?(\.[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)+$'; then
    die "LDAP_DOMAIN '$LDAP_DOMAIN' nao e um dominio DNS valido"
fi

LDAP_BASE_DN=""
OIFS="$IFS"
IFS='.'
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
LDAP_SEED_ROLE_MEMBER_FUNCIONARIO=""
LDAP_SEED_ROLE_MEMBER_GESTOR=""
LDAP_SEED_ROLE_MEMBER_FUNCIONARIO_RH=""
LDAP_SEED_ROLE_MEMBER_GESTOR_RH=""
LDAP_SEED_ROLE_MEMBER_ADMIN=""

if is_true "${LDAP_SEED_ON_INIT:-}"; then
    # colaborador-{id}: usuários dos colaboradores de exemplo (ids de backend/src/main/resources/db/demo).
    # Como na admissão, todo colaborador tem o perfil base FUNCIONARIO; os demais são delegados por cima.
    LDAP_SEED_ROLE_MEMBER_FUNCIONARIO="member: uid=usuario_funcionario,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-1,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-2,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-3,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-4,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-5,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-6,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-7,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-8,ou=users,${LDAP_BASE_DN}"
    LDAP_SEED_ROLE_MEMBER_GESTOR="member: uid=usuario_gestor,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-4,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-6,ou=users,${LDAP_BASE_DN}"
    LDAP_SEED_ROLE_MEMBER_FUNCIONARIO_RH="member: uid=usuario_funcionario_rh,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-2,ou=users,${LDAP_BASE_DN}"
    LDAP_SEED_ROLE_MEMBER_GESTOR_RH="member: uid=usuario_gestor_rh,ou=users,${LDAP_BASE_DN}
member: uid=colaborador-1,ou=users,${LDAP_BASE_DN}"
    LDAP_SEED_ROLE_MEMBER_ADMIN="member: uid=usuario_admin,ou=users,${LDAP_BASE_DN}"
fi

if [ -z "${LDAP_PASSWORD_SCHEME:-}" ]; then
    LDAP_PASSWORD_SCHEME='{SSHA}'
fi

LDAP_MAXSIZE="${LDAP_MAXSIZE:-1073741824}"
LDAP_LOG_LEVEL="${LDAP_LOG_LEVEL:-256}"
LDAP_URLS="${LDAP_URLS:-ldap:/// ldapi:///}"
LDAP_REINDEX_ON_START="${LDAP_REINDEX_ON_START:-true}"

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
LDAP_SEED_PASSWORD_HASH="${LDAP_SEED_PASSWORD_HASH:-}"

export LDAP_BASE_DN LDAP_ROOTDN LDAP_DC LDAP_DOMAIN LDAP_ORGANIZATION \
       LDAP_ADMIN_CN LDAP_ADMIN_PASSWORD_HASH LDAP_KEYCLOAK_BIND_CN \
       LDAP_KEYCLOAK_BIND_DN LDAP_KEYCLOAK_BIND_PASSWORD_HASH LDAP_SEED_PASSWORD_HASH \
       LDAP_SEED_ROLE_MEMBER_FUNCIONARIO LDAP_SEED_ROLE_MEMBER_GESTOR \
       LDAP_SEED_ROLE_MEMBER_FUNCIONARIO_RH LDAP_SEED_ROLE_MEMBER_GESTOR_RH \
       LDAP_SEED_ROLE_MEMBER_ADMIN \
       LDAP_DATA_DIR LDAP_MAXSIZE

log "dominio ......: $LDAP_DOMAIN"
log "base DN ......: $LDAP_BASE_DN"
log "rootdn .......: $LDAP_ROOTDN"
log "organizacao ..: $LDAP_ORGANIZATION"
log "esquema senha : $LDAP_PASSWORD_SCHEME"

mkdir -p "$LDAP_RUN_DIR" "$LDAP_DATA_DIR"

if [ "$(id -u)" -eq 0 ]; then
    chown "${LDAP_USER}:${LDAP_GROUP}" "$LDAP_RUN_DIR" "$LDAP_DATA_DIR"
    chmod 0750 "$LDAP_RUN_DIR"
    chmod 0700 "$LDAP_DATA_DIR"
fi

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
    chown "root:${LDAP_GROUP}" "$LDAP_CONF"
    chmod 0640 "$LDAP_CONF"
fi

as_ldap slaptest -Q -u -f "$LDAP_CONF" \
    || die "slapd.conf invalido (renderizado em $LDAP_CONF a partir de $conf_template)"

entry_count="$(count_entries)"
log "entradas encontradas em $LDAP_BASE_DN: $entry_count"

if [ "$entry_count" -eq 0 ]; then
    log "banco vazio — inicializando diretorio"
    bootstrap_ldif="${LDAP_RUN_DIR}/bootstrap.ldif"
    render "${LDAP_SHARE_DIR}/bootstrap.ldif.tmpl" "$bootstrap_ldif"
    own_for_slapd "$bootstrap_ldif"
    as_ldap slapadd -f "$LDAP_CONF" -b "$LDAP_BASE_DN" -l "$bootstrap_ldif" \
        || die "falha ao carregar as entradas iniciais"
    rm -f "$bootstrap_ldif"
    log "entradas iniciais carregadas ($LDAP_BASE_DN, $LDAP_ROOTDN)"

    if [ -d "$LDAP_INIT_DIR" ]; then
        for hook in "$LDAP_INIT_DIR"/*; do
            [ -e "$hook" ] || continue
            case "$hook" in
                *.sh)
                    log "hook: $hook"
                    # Hooks de inicialização distribuídos com a imagem.
                    # shellcheck disable=SC1090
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

    if [ "$(id -u)" -eq 0 ]; then
        chown -R "${LDAP_USER}:${LDAP_GROUP}" "$LDAP_DATA_DIR"
    fi

    date -u '+%Y-%m-%dT%H:%M:%SZ' > "$LDAP_SENTINEL" 2>/dev/null || true
    own_for_slapd "$LDAP_SENTINEL" 2>/dev/null || true
    log "inicializacao concluida"
else
    log "banco ja inicializado - pulando inicializacao"

    if is_true "${LDAP_SEED_ON_INIT:-}"; then
        warn "LDAP_SEED_ON_INIT esta ligado, mas o banco ja tem $entry_count entradas."
        warn "A carga de teste NAO sera aplicada. Para recarregar, remova o volume."
    fi

    if is_true "$LDAP_REINDEX_ON_START"; then
        log "reconstruindo indices"
        as_ldap slapindex -q -f "$LDAP_CONF" || warn "slapindex falhou; seguindo mesmo assim"
        if [ "$(id -u)" -eq 0 ]; then
            chown -R "${LDAP_USER}:${LDAP_GROUP}" "$LDAP_DATA_DIR"
        fi
    fi
fi

# Usuarios apagados antes do overlay refint deixaram o DN nos grupos de perfil; uma conta futura com
# o mesmo uid herdaria esses perfis. Com o slapd parado, remove apenas os valores "member" de
# ou=users cujo usuario nao existe mais. Valores fora desse formato nao sao tocados.
users_state="${LDAP_RUN_DIR}/users-state.txt"
groups_state="${LDAP_RUN_DIR}/groups-state.ldif"
dangling_ldif="${LDAP_RUN_DIR}/dangling-members.ldif"
as_ldap slapcat -f "$LDAP_CONF" -b "$LDAP_BASE_DN" -o ldif_wrap=no -a '(objectClass=inetOrgPerson)' \
    | sed -n 's/^dn: //p' > "$users_state" \
    || die "falha ao consultar os usuarios"
as_ldap slapcat -f "$LDAP_CONF" -b "$LDAP_BASE_DN" -o ldif_wrap=no -a '(objectClass=groupOfNames)' \
    > "$groups_state" \
    || die "falha ao consultar os grupos de perfil"
: > "$dangling_ldif"
group_dn=""
while IFS= read -r line; do
    case "$line" in
        "dn: "*)
            group_dn="${line#dn: }"
            ;;
        "member: uid="*",ou=users,${LDAP_BASE_DN}")
            member_dn="${line#member: }"
            if ! grep -qixF "$member_dn" "$users_state"; then
                printf 'dn: %s\nchangetype: modify\ndelete: member\nmember: %s\n-\n\n' \
                    "$group_dn" "$member_dn" >> "$dangling_ldif"
                log "removendo de ${group_dn%%,*} a referencia a ${member_dn%%,*}, que nao existe mais"
            fi
            ;;
    esac
done < "$groups_state"
if [ -s "$dangling_ldif" ]; then
    own_for_slapd "$dangling_ldif"
    as_ldap slapmodify -f "$LDAP_CONF" -b "$LDAP_BASE_DN" -l "$dangling_ldif" \
        || die "falha ao remover referencias a usuarios inexistentes"
fi
rm -f "$users_state" "$groups_state" "$dangling_ldif"

# O histórico pertence ao diretório que armazena os hashes; reconciliar somente a
# entrada de política ausente, com slapd parado, sem alterar políticas existentes.
policy_state="${LDAP_RUN_DIR}/password-policy-state.ldif"
as_ldap slapcat -f "$LDAP_CONF" -b "$LDAP_BASE_DN" \
    -a '(&(objectClass=pwdPolicy)(cn=volsung-password-policy))' > "$policy_state" \
    || die "falha ao consultar a politica de senhas"
if ! grep -q '^dn:' "$policy_state"; then
    policy_ldif="${LDAP_RUN_DIR}/password-policy.ldif"
    render "${LDAP_SHARE_DIR}/password-policy.ldif.tmpl" "$policy_ldif"
    own_for_slapd "$policy_ldif"
    as_ldap slapadd -f "$LDAP_CONF" -b "$LDAP_BASE_DN" -l "$policy_ldif" \
        || die "falha ao criar a politica de historico de senhas"
    rm -f "$policy_ldif"
fi
rm -f "$policy_state"

log "iniciando slapd"
exec slapd -u "$LDAP_USER" -g "$LDAP_GROUP" -f "$LDAP_CONF" \
           -h "$LDAP_URLS" -d "$LDAP_LOG_LEVEL"
