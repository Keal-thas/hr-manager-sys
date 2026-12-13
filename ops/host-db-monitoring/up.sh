#!/usr/bin/env bash
# 启动主体监控 (Prometheus + Grafana), 再叠加宿主机和数据库监控. 停止用 bash scripts/ops.sh down.
set -euo pipefail

cd "$(dirname "$0")/../.."

if [ ! -f ops/host-db-monitoring/mysqld-exporter.cnf ]; then
  echo "缺少 ops/host-db-monitoring/mysqld-exporter.cnf, 按同目录的 .example 填写"
  exit 1
fi

bash scripts/monitoring.sh
docker compose -f ops/monitoring/docker-compose.yml -f ops/host-db-monitoring/docker-compose.yml \
  --env-file ops/monitoring/.env up -d
