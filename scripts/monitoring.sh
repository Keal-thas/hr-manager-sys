#!/usr/bin/env bash
# 启动内网监控 (Prometheus + Grafana) 并等待可用.
# 首次运行生成 ops/monitoring/.env (随机 Grafana 密码, 不入库).
set -euo pipefail

cd "$(dirname "$0")/.."

env_file=ops/monitoring/.env
if [ ! -f "$env_file" ]; then
  echo "[monitoring] 生成 $env_file"
  (umask 077; printf 'HRMS_GRAFANA_ADMIN_PASSWORD=%s\n' "${HRMS_GRAFANA_ADMIN_PASSWORD:-$(openssl rand -hex 12)}" > "$env_file")
fi

# 宿主机端口可由 ops/monitoring/.env 的 HRMS_PROMETHEUS_PORT / HRMS_GRAFANA_PORT 覆盖, 默认 9090 / 3000
set -a; . "$env_file"; set +a
prom_port=${HRMS_PROMETHEUS_PORT:-9090}
grafana_port=${HRMS_GRAFANA_PORT:-3000}

# Docker Desktop (Mac, Windows) 的虚拟机不支持 rslave; Linux 服务器用 compose 文件里的默认值
case "$(uname -s)" in
  Linux) ;;
  *) export HRMS_HOST_MOUNT_MODE="${HRMS_HOST_MOUNT_MODE:-ro}" ;;
esac

docker compose -f ops/monitoring/docker-compose.yml --env-file "$env_file" up -d

for _ in $(seq 1 60); do
  if curl -fsS -o /dev/null http://127.0.0.1:$prom_port/-/ready; then
    echo "[monitoring] Prometheus http://127.0.0.1:$prom_port, Grafana http://127.0.0.1:$grafana_port"
    echo "[monitoring] Grafana 账号 admin, 密码见 $env_file"
    exit 0
  fi
  sleep 1
done
echo "[monitoring] 启动超时, 查看: docker logs hr-prometheus"
exit 1
