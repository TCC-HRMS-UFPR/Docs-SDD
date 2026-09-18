# =============================================================================
#  init-dit.sh — carga do DIT de teste (hook de inicializacao)
#
#  Escrito por Claude (Opus 5) em 2026-09-17.
#  Instalado na imagem como /docker-entrypoint-init.d/10-init-dit.sh
# =============================================================================
#
#  ESTE ARQUIVO E CARREGADO COM `.` (source), NAO EXECUTADO
#
#  Consequencias praticas, e elas importam:
#
#    - NAO tem shebang e NAO precisa de bit de execucao. Um shebang aqui so
#      enganaria quem le, sugerindo que da para rodar o arquivo direto.
#    - NAO pode chamar `exit`. Um exit aqui encerraria o proprio entrypoint,
#      e o container morreria sem nunca subir o slapd. Para abortar com erro,
#      use `die` (que e justamente um exit, mas com mensagem clara e
#      intencional). Para desistir sem erro, use `return`.
#    - Herda tudo do entrypoint: as funcoes log, warn, die, is_true, render,
#      own_for_slapd, as_ldap, hash_password, e todas as variaveis LDAP_*
#      ja derivadas e validadas. E por isso que este arquivo tem 15 linhas
#      uteis em vez de recalcular o base DN e reabrir a configuracao.
#
#  QUANDO RODA
#
#  Somente no primeiro boot com o volume vazio. O entrypoint varre o diretorio
#  /docker-entrypoint-init.d apenas dentro do bloco de inicializacao — do mesmo
#  jeito que a imagem oficial do postgres trata o /docker-entrypoint-initdb.d.
#  Reiniciar o container nao recarrega nada; para recarregar, apague o volume.
#
#  O PORTAO DE AMBIENTE
#
#  A carga so acontece se LDAP_SEED_ON_INIT estiver ligado. Em producao a
#  variavel fica ausente, entao o diretorio nasce valido porem vazio: so o
#  sufixo e o cn=admin, criados pelo bootstrap.ldif.tmpl.
#
#  Isso e deliberado. Os cinco usuarios daqui sao ficticios, e um deles
#  (usuario_admin) e membro do grupo ADMIN. Contas ficticias com autorizacao
#  real em um diretorio de producao sao o tipo de coisa que ninguem audita
#  depois.
# =============================================================================

if is_true "${LDAP_SEED_ON_INIT:-}"; then

    # A senha e obrigatoria quando a carga esta ligada.
    #
    # Falhar aqui e proposital, em vez de inventar um valor padrao: uma senha
    # padrao em um seed de teste vira, invariavelmente, a senha que sobrevive
    # ate algum ambiente que importa.
    [ -n "${LDAP_SEED_PASSWORD:-}" ] \
        || die "LDAP_SEED_ON_INIT esta ligado, mas LDAP_SEED_PASSWORD nao foi definida"

    # O template referencia o token LDAP_SEED_PASSWORD_HASH. O export e
    # obrigatorio: o envsubst le do ambiente do processo, nao das variaveis do
    # shell. Sem ele o token viraria string vazia e os cinco usuarios entrariam
    # no diretorio com userPassword em branco — sem erro nenhum no boot.
    LDAP_SEED_PASSWORD_HASH="$(hash_password "$LDAP_SEED_PASSWORD")"
    export LDAP_SEED_PASSWORD_HASH

    _seed_ldif="${LDAP_RUN_DIR}/dit.ldif"
    render "${LDAP_SHARE_DIR}/dit.ldif.tmpl" "$_seed_ldif"
    own_for_slapd "$_seed_ldif"

    log "carregando DIT de teste em $LDAP_BASE_DN"

    # Sem -q: a validacao de schema fica ligada. Em 12 entradas o custo e
    # irrelevante, e assim um erro de digitacao no template aparece agora,
    # com mensagem legivel, em vez de virar um banco inconsistente.
    as_ldap slapadd -f "$LDAP_CONF" -b "$LDAP_BASE_DN" -l "$_seed_ldif" \
        || die "falha ao carregar o DIT de teste"

    # Apagar o arquivo renderizado: ele contem o hash das senhas de teste.
    rm -f "$_seed_ldif"

    # Limpar o hash do ambiente para que ele nao seja herdado pelo processo do
    # slapd mais adiante (o slapd aparece no `ps` de quem tiver acesso ao
    # container).
    unset LDAP_SEED_PASSWORD_HASH _seed_ldif

    log "DIT de teste carregado: 5 usuarios em ou=users, 5 papeis em ou=roles"

else
    log "LDAP_SEED_ON_INIT desligado — DIT de teste nao sera carregado"
fi
