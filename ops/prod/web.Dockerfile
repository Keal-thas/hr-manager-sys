# syntax=docker/dockerfile:1
# 前端生产镜像: Node 阶段构建 web/dist, Nginx 阶段提供页面并反代后端.
ARG NODE_IMAGE=node:20-bookworm
ARG NGINX_IMAGE=nginx:1.27-alpine

FROM ${NODE_IMAGE} AS build
WORKDIR /src/web
COPY web/package.json web/package-lock.json ./
RUN npm ci
COPY web/ ./
RUN npm run build

FROM ${NGINX_IMAGE}
COPY --from=build /src/web/dist /usr/share/nginx/html
COPY ops/nginx/hr-manager.docker.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
