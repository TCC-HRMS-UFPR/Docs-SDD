FROM node:24.19.0-bookworm-slim AS build

WORKDIR /app

COPY package.json package-lock.json ./

RUN npm ci

COPY . .

RUN npm run build

FROM nginx:1.31.3-alpine3.24 AS runtime

COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY nginx/spa-security-headers.conf /etc/nginx/snippets/spa-security-headers.conf
COPY nginx/runtime-config.json.template /usr/share/nginx/runtime-config.json.template
# O prefixo 40 mantém a execução após os scripts padrão de inicialização do Nginx.
COPY nginx/runtime-config.sh /docker-entrypoint.d/40-runtime-config.sh
RUN mkdir -p /etc/nginx/snippets \
    && chmod 0555 /docker-entrypoint.d/40-runtime-config.sh

EXPOSE 8080

# O CI fornece o Angular compilado e verificado na mesma execução.
FROM runtime AS ci-runtime
COPY .ci/ /usr/share/nginx/html

FROM runtime AS production
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html
