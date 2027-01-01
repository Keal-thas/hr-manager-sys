#!/usr/bin/env bash
# 作用: 分档执行本地检查: 编译, 前端单测, check.sh 或 E2E.
# 用法: bash scripts/test/agent-check.sh [quick|standard|full]
# 说明: 需要宿主机 JDK 8, Maven, Node, MySQL 8 和对象存储; 只跑 Docker 测试请用 scripts/test/docker-test.sh.
set -euo pipefail

cd "$(dirname "$0")/../.."

mode="${1:-standard}"

if [ ! -d web/node_modules ]; then
  echo "web/node_modules not found, run: cd web && npm ci"
  exit 1
fi

case "$mode" in
  quick)
    echo "[agent-check] backend compile"
    mvn -B -ntp -q -DskipTests compile
    echo "[agent-check] frontend unit tests"
    (cd web && npm test)
    ;;
  standard)
    echo "[agent-check] standard checks"
    bash scripts/test/check.sh
    ;;
  full)
    echo "[agent-check] full checks"
    bash scripts/test/check.sh
    echo "[agent-check] e2e"
    bash scripts/test/e2e.sh
    ;;
  *)
    echo "usage: bash scripts/test/agent-check.sh [quick|standard|full]"
    exit 1
    ;;
esac

echo "[agent-check] $mode passed"
