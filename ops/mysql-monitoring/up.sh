#!/usr/bin/env bash
# 作用: 启动主体监控 (Prometheus + Grafana), 再叠加 MySQL 监控 mysqld-exporter.
# 用法: bash ops/mysql-monitoring/up.sh
# 说明: 需要 ops/mysql-monitoring/mysqld-exporter.cnf; 需要 Docker; 停止用 bash scripts/ops/ops.sh down.
set -euo pipefail

cd "$(dirname "$0")/../.."

if [ ! -f ops/mysql-monitoring/mysqld-exporter.cnf ]; then
  echo "缺少 ops/mysql-monitoring/mysqld-exporter.cnf, 按同目录的 .example 填写"
  exit 1
fi

bash scripts/ops/monitoring.sh

files=(-f ops/monitoring/docker-compose.yml -f ops/mysql-monitoring/docker-compose.yml)
# 如果宿主机监控已经启动, 保留它的 overlay, 避免重建 Prometheus 时丢掉 host 配置
if docker inspect hr-node-exporter >/dev/null 2>&1; then
  files+=(-f ops/host-monitoring/docker-compose.yml)
fi

docker compose "${files[@]}" --env-file ops/monitoring/.env up -d
