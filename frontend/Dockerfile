FROM node:24-alpine AS build
WORKDIR /workspace
COPY package.json package-lock.json ./
RUN npm ci --no-audit --prefer-offline
COPY . .
RUN npm run build

FROM caddy:2.10-alpine
COPY --from=build /workspace/dist /srv
COPY Caddyfile /etc/caddy/Caddyfile
EXPOSE 80 443
