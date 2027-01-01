#!/usr/bin/env bash
# 作用: 在 Docker Compose 里跑后端 verify, 前端单测/构建和 E2E; 结束后删除容器.
# 用法: bash scripts/test/docker-test.sh [backend-test|web-test|e2e ...]
# 说明: 不带参数按 backend-test -> web-test -> e2e 全跑; 数据卷缓存保留;
#       只跑 e2e 前需要先跑过 web-test 生成 web/dist.
set -euo pipefail

cd "$(dirname "$0")/../.."

compose() {
  docker compose -f ops/test/docker-compose.yml "$@"
}

trap 'compose down --remove-orphans' EXIT
# 上次手动运行留下的容器里有旧数据, E2E 要从空库开始
compose down --remove-orphans

steps=("$@")
[ ${#steps[@]} -gt 0 ] || steps=(backend-test web-test e2e)

for step in "${steps[@]}"; do
  echo "[docker-test] $step"
  if ! compose run --rm "$step"; then
    [ "$step" = e2e ] && compose logs --tail 100 backend
    exit 1
  fi
done

echo "[docker-test] passed"
