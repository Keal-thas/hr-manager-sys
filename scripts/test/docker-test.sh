#!/usr/bin/env bash
# 在 Docker 里跑全量测试: 后端 verify, 前端单测和构建, E2E. 结束后删掉容器, 缓存数据卷保留.
# 只跑一部分: bash scripts/test/docker-test.sh backend-test (或 web-test, e2e; e2e 需要先跑过 web-test)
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
