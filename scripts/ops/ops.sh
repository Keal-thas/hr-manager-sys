#!/usr/bin/env bash
# 一条命令管理本机基础设施: 对象存储 + 监控.
#   bash scripts/ops/ops.sh up      启动 (日志采集用 COMPOSE_PROFILES=logs; 宿主机监控见 ops/host-monitoring; MySQL 监控见 ops/mysql-monitoring)
#   bash scripts/ops/ops.sh down    停止并删除容器, 数据卷保留
#   bash scripts/ops/ops.sh status  查看运行状态
# 容器不会自动重启, 机器或 Docker 重启后需要重新 up.
set -euo pipefail

cd "$(dirname "$0")/../.."

compose_down() {
  local dir=$1
  local env_file=$dir/.env
  if [ -f "$env_file" ]; then
    COMPOSE_PROFILES='*' docker compose -f "$dir/docker-compose.yml" --env-file "$env_file" down --remove-orphans
  else
    # 未生成 .env 说明没启动过, 给占位值让 compose 能解析文件
    COMPOSE_PROFILES='*' HRMS_GRAFANA_ADMIN_PASSWORD=x HRMS_S3_ACCESS_KEY=x HRMS_S3_SECRET_KEY=x \
      docker compose -f "$dir/docker-compose.yml" down --remove-orphans
  fi
}

case "${1:-}" in
  up)
    bash scripts/ops/storage.sh
    bash scripts/ops/monitoring.sh
    ;;
  down)
    compose_down ops/monitoring
    compose_down ops/storage
    ;;
  status)
    docker ps --filter name=hr- --format 'table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}'
    ;;
  *)
    echo "用法: bash scripts/ops/ops.sh up|down|status" >&2
    exit 2
    ;;
esac
