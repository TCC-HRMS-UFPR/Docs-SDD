FROM node:24.19.0-bookworm-slim AS build

WORKDIR /app

COPY package.json package-lock.json ./

RUN npm ci

COPY . .

RUN npm run build

FROM nginx:1.31.3-alpine3.24

COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY nginx/spa-security-headers.conf /etc/nginx/snippets/spa-security-headers.conf
COPY nginx/runtime-config.json.template /usr/share/nginx/runtime-config.json.template
COPY nginx/40-runtime-config.sh /docker-entrypoint.d/40-runtime-config.sh
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html

RUN mkdir -p /etc/nginx/snippets \
    && chmod 0555 /docker-entrypoint.d/40-runtime-config.sh

EXPOSE 8080
