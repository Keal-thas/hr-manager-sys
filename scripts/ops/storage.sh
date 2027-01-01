#!/usr/bin/env bash
# 作用: 启动本地 S3 对象存储 silo 容器并等待可用; 开发, 测试, E2E 和 CI 共用.
# 用法: bash scripts/ops/storage.sh
# 说明: 已设置 HRMS_S3_ENDPOINT 时直接跳过; 首次生成 ops/storage/.env; 需要 Docker.
set -euo pipefail

cd "$(dirname "$0")/../.."

if [ -n "${HRMS_S3_ENDPOINT:-}" ]; then
  echo "[storage] HRMS_S3_ENDPOINT 已设置, 使用外部对象存储"
  exit 0
fi

env_file=ops/storage/.env
if [ ! -f "$env_file" ]; then
  echo "[storage] 生成本地密钥 $env_file"
  (umask 077; printf 'HRMS_S3_ACCESS_KEY=%s\nHRMS_S3_SECRET_KEY=%s\n' \
    "${HRMS_S3_ACCESS_KEY:-hrlocal}" "${HRMS_S3_SECRET_KEY:-$(openssl rand -hex 20)}" > "$env_file")
fi

docker compose -f ops/storage/docker-compose.yml up -d

for _ in $(seq 1 60); do
  if curl -fsS -o /dev/null http://127.0.0.1:9000/minio/health/ready; then
    echo "[storage] 就绪: http://127.0.0.1:9000"
    exit 0
  fi
  sleep 1
done
echo "[storage] 启动超时, 查看: docker logs hr-storage"
exit 1
