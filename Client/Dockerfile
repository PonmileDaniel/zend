# Stage 1: Build the React application
FROM node:24.22.3-alpine AS build

WORKDIR /app

COPY package*.json ./
RUN npm ci

COPY . .


RUN npm run build

# Stage 2: Serve the production build using Caddy
FROM caddy:2-alpine

COPY Caddyfile /etc/caddy/Caddyfile
COPY --from=build /app/dist /srv

EXPOSE 80
EXPOSE 443
EXPOSE 443/udp