#!/usr/bin/env bash
# 作用: 启动主体监控 (Prometheus + Grafana), 再叠加宿主机监控 node-exporter.
# 用法: bash ops/host-monitoring/up.sh
# 说明: 需要 Docker; 停止用 bash scripts/ops/ops.sh down; 如果 MySQL 监控已启动会保留其配置.
set -euo pipefail

cd "$(dirname "$0")/../.."

bash scripts/ops/monitoring.sh

files=(-f ops/monitoring/docker-compose.yml -f ops/host-monitoring/docker-compose.yml)
# 如果 MySQL 监控已经启动, 保留它的 overlay, 避免重建 Prometheus 时丢掉 mysql 配置
if docker inspect hr-mysqld-exporter >/dev/null 2>&1 && [ -f ops/mysql-monitoring/mysqld-exporter.cnf ]; then
  files+=(-f ops/mysql-monitoring/docker-compose.yml)
fi

docker compose "${files[@]}" --env-file ops/monitoring/.env up -d
