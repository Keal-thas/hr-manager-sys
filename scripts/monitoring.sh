#!/usr/bin/env bash
# 启动内网监控 (Prometheus + Grafana) 并等待可用.
# 首次运行生成 ops/monitoring/.env (随机 Grafana 密码, 不入库).
set -euo pipefail

cd "$(dirname "$0")/.."

env_file=ops/monitoring/.env
if [ ! -f "$env_file" ]; then
  echo "[monitoring] 生成 $env_file"
  (umask 077; printf 'GRAFANA_ADMIN_PASSWORD=%s\n' "${GRAFANA_ADMIN_PASSWORD:-$(openssl rand -hex 12)}" > "$env_file")
fi

docker compose -f ops/monitoring/docker-compose.yml --env-file "$env_file" up -d

for _ in $(seq 1 60); do
  if curl -fsS -o /dev/null http://127.0.0.1:9090/-/ready; then
    echo "[monitoring] Prometheus http://127.0.0.1:9090, Grafana http://127.0.0.1:3000"
    echo "[monitoring] Grafana 账号 admin, 密码见 $env_file"
    exit 0
  fi
  sleep 1
done
echo "[monitoring] 启动超时, 查看: docker logs hr-prometheus"
exit 1
