#!/bin/bash
# Alinha as contas colaborador-{id} do realm aos colaboradores do seed de demonstração.
#
# A cada subida o perfil "demo" recria os colaboradores 1 a 9 no PostgreSQL, mas as contas do
# Keycloak/LDAP persistem. Contas criadas por admissões (colaborador-9, -10, ...) ou contas antigas
# com o id de um colaborador do seed e outro e-mail impediriam as próximas efetivações.
#
# O que faz, sempre pela Admin API do Keycloak (a federação é WRITABLE, então o LDAP acompanha):
#   - remove contas cujo username é exatamente colaborador-N com N fora do seed, ou com N do seed
#     e e-mail diferente do seed;
#   - cria as contas do seed que faltarem e completa os grupos de perfil delas.
# Nenhuma outra conta é tocada: usuario_*, administradores e contas de serviço não casam com o filtro.
#
# Uso (dentro da imagem do Keycloak, na rede "identity"):
#   DEMO_SYNC_MODE=simular  -> só lista o que seria feito (padrão)
#   DEMO_SYNC_MODE=aplicar  -> aplica
#   sincronizar-usuarios-demo.sh verificar DIT_LDIF SEED_SQL
#                           -> sem Keycloak: confere a lista abaixo com o LDIF e o SQL do seed (CI)
#
# Variáveis: KEYCLOAK_URL, KEYCLOAK_USER, KC_CLI_PASSWORD (lida pelo kcadm.sh, nunca vai para a
# linha de comando), KEYCLOAK_REALM (padrão volsung) e DEMO_SEED_PASSWORD (só para criar contas).
set -euo pipefail

# id|e-mail|nome|sobrenome|perfis além de FUNCIONARIO. Mesmo conteúdo de
# infra/openldap/seed/dit.ldif.template, infra/openldap/entrypoint.sh e db/demo/01-colaboradores.sql.
readonly SEED='1|helena.duarte@exemplo.com|Helena|Duarte Martins|GESTOR_RH
2|rafael.moreira@exemplo.com|Rafael|Moreira Santos|FUNCIONARIO_RH
3|camila.souza@exemplo.com|Camila|Souza Oliveira|
4|bruno.almeida@exemplo.com|Bruno|Almeida Rocha|GESTOR
5|juliana.pereira@exemplo.com|Juliana|Pereira Lima|
6|lucas.ferreira@exemplo.com|Lucas|Ferreira Gomes|GESTOR
7|mariana.costa@exemplo.com|Mariana|Costa Ribeiro|
8|pedro.lima@exemplo.com|Pedro|Lima Carvalho|'

readonly PADRAO_USERNAME='^colaborador-([1-9][0-9]*)$'
readonly KCADM=/opt/keycloak/bin/kcadm.sh

log() { printf '[demo-sync] %s\n' "$*"; }
falha() { printf '[demo-sync] ERRO: %s\n' "$*" >&2; exit 1; }

minusculas() { printf '%s' "$1" | tr '[:upper:]' '[:lower:]'; }

# Mostra só o domínio: e-mails de contas fora do seed podem ser dados pessoais.
mascarar_email() {
    local email=$1
    if [[ -z "$email" ]]; then
        printf '(sem e-mail)'
    else
        printf '***@%s' "${email#*@}"
    fi
}

seed_campo() { # id campo(2=e-mail, 3=nome, 4=sobrenome, 5=perfis); vazio se o id não é do seed
    printf '%s\n' "$SEED" | grep "^$1|" | cut -d'|' -f"$2" || true
}

seed_ids() { printf '%s\n' "$SEED" | cut -d'|' -f1; }

verificar() {
    local dit=$1 sql=$2 id email bloco erros=0
    [[ -f "$dit" && -f "$sql" ]] || falha "arquivos do seed não encontrados"
    for id in $(seed_ids); do
        email=$(seed_campo "$id" 2)
        bloco=$(sed -n "/^dn: uid=colaborador-${id},/,/^\$/p" "$dit")
        if ! printf '%s\n' "$bloco" | grep -qx "mail: ${email}"; then
            log "colaborador-${id}: e-mail diferente em $(basename "$dit")"; erros=1
        fi
        if ! grep -q "^ *(${id}, .*'${email}'" "$sql"; then
            log "colaborador-${id}: e-mail diferente em $(basename "$sql")"; erros=1
        fi
    done
    if grep -o '^dn: uid=colaborador-[0-9]*' "$dit" | cut -d- -f2 | grep -vqxF "$(seed_ids)"; then
        log "o LDIF tem colaboradores que não estão na lista do script"; erros=1
    fi
    [[ $erros -eq 0 ]] || falha "a lista do seed divergiu; ajuste os três arquivos juntos"
    log "lista do seed confere com o LDIF e o SQL"
}

if [[ "${1:-}" == verificar ]]; then
    verificar "${2:-}" "${3:-}"
    exit 0
fi

: "${KEYCLOAK_URL:?KEYCLOAK_URL precisa estar definido}"
: "${KEYCLOAK_USER:?KEYCLOAK_USER precisa estar definido}"
: "${KC_CLI_PASSWORD:?KC_CLI_PASSWORD precisa estar definido}"
readonly REALM="${KEYCLOAK_REALM:-volsung}"
readonly MODO="${DEMO_SYNC_MODE:-simular}"
[[ "$MODO" == simular || "$MODO" == aplicar ]] || falha "DEMO_SYNC_MODE deve ser simular ou aplicar"

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
readonly CONFIG="$TMP/kcadm.config"

kc() { "$KCADM" "$@" --config "$CONFIG"; }

kc config credentials --server "$KEYCLOAK_URL" --realm master --user "$KEYCLOAK_USER" >/dev/null 2>&1 \
    || falha "não foi possível autenticar na Admin API do Keycloak"

# id,username,email de todas as contas cujo username começa com colaborador- (o filtro exato vem depois).
kc get users -r "$REALM" -q search=colaborador- -q briefRepresentation=true --offset 0 --limit 10000 \
    --fields id,username,email --format csv --noquotes > "$TMP/usuarios.csv" \
    || falha "não foi possível listar as contas do realm"

remover=()
declare -A existentes=()
while IFS=, read -r uid username email; do
    [[ "$username" =~ $PADRAO_USERNAME ]] || continue
    numero=${BASH_REMATCH[1]}
    esperado=$(seed_campo "$numero" 2)
    if [[ -z "$esperado" ]]; then
        remover+=("$uid|$username|fora do seed|$(mascarar_email "$email")")
    elif [[ "$(minusculas "$email")" != "$esperado" ]]; then
        remover+=("$uid|$username|id do seed com outro e-mail|$(mascarar_email "$email")")
    else
        existentes[$numero]=$uid
    fi
done < "$TMP/usuarios.csv"

criar=()
for id in $(seed_ids); do
    [[ -n "${existentes[$id]:-}" ]] || criar+=("$id")
done

log "modo: $MODO (realm $REALM)"
if [[ ${#remover[@]} -eq 0 ]]; then
    log "nenhuma conta a remover"
else
    log "contas a remover (${#remover[@]}):"
    for item in "${remover[@]}"; do
        IFS='|' read -r _ username motivo email <<< "$item"
        log "  - $username ($motivo; $email)"
    done
fi
if [[ ${#criar[@]} -eq 0 ]]; then
    log "todas as contas do seed existem"
else
    log "contas do seed a criar: $(printf 'colaborador-%s ' "${criar[@]}")"
fi

grupo_id() {
    kc get groups -r "$REALM" -q search="$1" -q exact=true --fields id,name --format csv --noquotes \
        | grep ",$1\$" | cut -d, -f1 | head -n1
}

grupos_do_seed() { printf 'FUNCIONARIO %s' "$(seed_campo "$1" 5)"; }

completar_grupos() { # id-do-seed uid-keycloak
    local atuais grupo gid
    atuais=$(kc get "users/$2/groups" -r "$REALM" --fields name --format csv --noquotes)
    for grupo in $(grupos_do_seed "$1"); do
        if ! printf '%s\n' "$atuais" | grep -qx "$grupo"; then
            if [[ "$MODO" == aplicar ]]; then
                gid=$(grupo_id "$grupo")
                [[ -n "$gid" ]] || falha "grupo $grupo não encontrado no realm"
                kc update "users/$2/groups/$gid" -r "$REALM" -n >/dev/null
            fi
            log "colaborador-$1: grupo $grupo $([[ "$MODO" == aplicar ]] && echo adicionado || echo 'seria adicionado')"
        fi
    done
}

for id in "${!existentes[@]}"; do
    completar_grupos "$id" "${existentes[$id]}"
done

if [[ "$MODO" == simular ]]; then
    log "simulação concluída; nada foi alterado. Use DEMO_SYNC_MODE=aplicar para aplicar."
    exit 0
fi

if [[ ${#criar[@]} -gt 0 && -z "${DEMO_SEED_PASSWORD:-}" ]]; then
    falha "DEMO_SEED_PASSWORD (LDAP_SEED_PASSWORD) ausente: sem ela não é possível criar as contas do seed"
fi

for item in "${remover[@]}"; do
    IFS='|' read -r uid username _ _ <<< "$item"
    # Confere de novo pelo id antes de apagar, para não depender só da listagem.
    atual=$(kc get "users/$uid" -r "$REALM" --fields username --format csv --noquotes)
    [[ "$atual" == "$username" && "$atual" =~ $PADRAO_USERNAME ]] \
        || falha "a conta $uid mudou desde a listagem; nada foi removido a partir dela"
    # Sai dos grupos antes: apagar o usuário não tira o "member" dos grupos do LDAP, e uma conta
    # futura com o mesmo uid herdaria os perfis.
    while IFS= read -r gid; do
        [[ -n "$gid" ]] && kc delete "users/$uid/groups/$gid" -r "$REALM"
    done < <(kc get "users/$uid/groups" -r "$REALM" --fields id --format csv --noquotes)
    kc delete "users/$uid" -r "$REALM"
    log "removida: $username"
done

json_texto() { # escapa \ e " para JSON
    local valor=${1//\\/\\\\}
    printf '"%s"' "${valor//\"/\\\"}"
}

for id in "${criar[@]}"; do
    uid=$(kc create users -r "$REALM" -i -f - <<EOF
{"username":"colaborador-$id","email":$(json_texto "$(seed_campo "$id" 2)"),"firstName":$(json_texto "$(seed_campo "$id" 3)"),"lastName":$(json_texto "$(seed_campo "$id" 4)"),"enabled":true,"emailVerified":false}
EOF
)
    [[ -n "$uid" ]] || falha "não foi possível criar colaborador-$id"
    kc update "users/$uid/reset-password" -r "$REALM" -f - >/dev/null <<EOF
{"type":"password","temporary":false,"value":$(json_texto "$DEMO_SEED_PASSWORD")}
EOF
    completar_grupos "$id" "$uid"
    log "criada: colaborador-$id"
done

log "sincronização concluída"
