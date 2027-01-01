#!/usr/bin/env bash
# 在 Docker 里启动本机完整环境 (MySQL, 对象存储, 后端, 前端). 只需要 Docker.
#   bash scripts/dev/docker-local.sh up      启动并等到可用 (首次要下载依赖, 约几分钟)
#   bash scripts/dev/docker-local.sh down    停止并删除容器, 数据保留
#   bash scripts/dev/docker-local.sh clean   连数据一起删 (从空库重来), 依赖缓存保留
#   bash scripts/dev/docker-local.sh purge   删得更彻底: 数据和依赖缓存全部删除 (clean room)
#   bash scripts/dev/docker-local.sh logs [服务名]
set -euo pipefail

cd "$(dirname "$0")/../.."

compose() {
  docker compose -f ops/local/docker-compose.yml "$@"
}

case "${1:-up}" in
  up)
    compose up -d
    echo "[local] 等待后端启动 (首次编译较慢)..."
    for _ in $(seq 1 180); do
      if curl -fsS -o /dev/null http://127.0.0.1:8080/api/health; then break; fi
      sleep 5
    done
    curl -fsS -o /dev/null http://127.0.0.1:8080/api/health || { echo "[local] 后端启动超时: bash scripts/dev/docker-local.sh logs backend"; exit 1; }
    echo "[local] 等待前端启动..."
    for _ in $(seq 1 120); do
      if curl -fsS -o /dev/null http://127.0.0.1:5173/internal/; then break; fi
      sleep 3
    done
    curl -fsS -o /dev/null http://127.0.0.1:5173/internal/ || { echo "[local] 前端启动超时: bash scripts/dev/docker-local.sh logs web"; exit 1; }
    cat <<'MSG'
[local] 就绪
  管理端   http://localhost:5173/internal/
  手机页   http://localhost:5173/external/
  接口文档 http://localhost:8080/swagger-ui.html
  对象存储控制台 http://localhost:9001  (hrlocal / hrlocal-only-secret)
  数据库   127.0.0.1:13306  root / root, 库 hr_dev
  演示账号 管理员 10001 / Admin1234, 人事 10002 / Hr123456, 员工 10003 / Emp123456
MSG
    ;;
  down) compose down --remove-orphans ;;
  clean)
    compose down --remove-orphans
    docker volume rm -f hr-local_mysql-data hr-local_storage-data >/dev/null
    ;;
  purge) compose down --remove-orphans --volumes ;;
  logs) shift; compose logs --tail 100 -f "$@" ;;
  *) echo "用法: $0 up|down|clean|purge|logs"; exit 1 ;;
esac
