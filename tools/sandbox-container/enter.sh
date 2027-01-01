#!/usr/bin/env bash
# 作用: 进入正在运行的 agent 沙箱容器, 打开仓库目录的 bash.
# 用法: bash tools/sandbox-container/enter.sh
set -euo pipefail
cd "$(dirname "$0")"
docker compose exec sandbox bash -lc 'cd /workspace/hr-manager-sys && exec bash'
