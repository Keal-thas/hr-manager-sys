#!/usr/bin/env bash
# 作用: 停止并删除 agent 沙箱容器.
# 用法: bash tools/sandbox-container/down.sh
set -euo pipefail
cd "$(dirname "$0")"
docker compose down
