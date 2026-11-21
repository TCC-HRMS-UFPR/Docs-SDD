# shellcheck shell=sh
if is_true "${LDAP_SEED_ON_INIT:-}"; then
    [ -n "${LDAP_SEED_PASSWORD:-}" ] \
        || die "LDAP_SEED_ON_INIT esta ligado, mas LDAP_SEED_PASSWORD nao foi definida"

    LDAP_SEED_PASSWORD_HASH="$(hash_password "$LDAP_SEED_PASSWORD")"
    export LDAP_SEED_PASSWORD_HASH

    _seed_ldif="${LDAP_RUN_DIR}/dit.ldif"
    render "${LDAP_SHARE_DIR}/dit.ldif.tmpl" "$_seed_ldif"
    own_for_slapd "$_seed_ldif"

    log "carregando DIT de teste em $LDAP_BASE_DN"
    as_ldap slapadd -f "$LDAP_CONF" -b "$LDAP_BASE_DN" -l "$_seed_ldif" \
        || die "falha ao carregar o DIT de teste"
    rm -f "$_seed_ldif"
    unset LDAP_SEED_PASSWORD_HASH _seed_ldif
    log "DIT de teste carregado: 5 usuarios de papel, 8 colaboradores de exemplo e associacoes em ou=roles"
else
    log "LDAP_SEED_ON_INIT desligado — DIT de teste nao sera carregado"
fi
