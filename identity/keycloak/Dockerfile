FROM node:24.19.0-bookworm-slim AS theme-build

RUN apt-get update \
    && apt-get install --no-install-recommends --yes maven openjdk-17-jdk-headless \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /workspace/theme

COPY theme/package.json theme/package-lock.json ./
# O build não executa scripts arbitrários de dependências transitivas. O tema
# funciona com os binários distribuídos pelo pacote e o JAR é validado adiante.
RUN npm ci --ignore-scripts

COPY theme/ ./
COPY scripts/verify-keycloak-theme.sh /usr/local/bin/verify-keycloak-theme

RUN sed -i 's/\r$//' /usr/local/bin/verify-keycloak-theme \
    && npm run build-keycloak-theme \
    && sh /usr/local/bin/verify-keycloak-theme \
      /workspace/theme/dist_keycloak/keycloak-theme-for-kc-all-other-versions.jar

FROM quay.io/keycloak/keycloak:26.8.1@sha256:79c623a22abacf3fe6c00a5fb30f5b7843d717b234033b80995891c06116d244 AS keycloak-build

ENV KC_DB=postgres \
    KC_HEALTH_ENABLED=true \
    KC_METRICS_ENABLED=false \
    KC_HTTP_RELATIVE_PATH=/auth

WORKDIR /opt/keycloak

COPY --from=theme-build --chown=keycloak:keycloak \
  /workspace/theme/dist_keycloak/keycloak-theme-for-kc-all-other-versions.jar \
  /opt/keycloak/providers/volsung-keycloak-theme.jar

COPY --chown=keycloak:keycloak account-theme/ /opt/keycloak/themes/
COPY --chown=keycloak:keycloak email-theme/ /opt/keycloak/themes/

# A data estável evita divergência de timestamp entre o `kc.sh build` e o
# runtime otimizado, comportamento documentado pelo Keycloak para providers.
RUN touch -m --date=@1743465600 /opt/keycloak/providers/volsung-keycloak-theme.jar \
    && /opt/keycloak/bin/kc.sh build

FROM quay.io/keycloak/keycloak:26.8.1@sha256:79c623a22abacf3fe6c00a5fb30f5b7843d717b234033b80995891c06116d244

ENV KC_DB=postgres \
    KC_HEALTH_ENABLED=true \
    KC_METRICS_ENABLED=false \
    KC_HTTP_RELATIVE_PATH=/auth

COPY --from=keycloak-build /opt/keycloak/ /opt/keycloak/
