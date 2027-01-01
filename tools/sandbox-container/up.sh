#!/usr/bin/env bash
# 作用: 构建并启动 agent 沙箱和 MySQL 容器.
# 用法: 先在 tools/sandbox-container/.env 填写配置, 再执行 bash tools/sandbox-container/up.sh
set -euo pipefail
cd "$(dirname "$0")"

if [ -z "${GITHUB_TOKEN:-}" ] && command -v gh >/dev/null 2>&1; then
  GITHUB_TOKEN="$(gh auth token 2>/dev/null || true)"
fi
export GITHUB_TOKEN="${GITHUB_TOKEN:-}"

docker compose up -d --build
docker compose ps
