#!/usr/bin/env bash
# 作用: 在宿主机构建前端并运行 Playwright E2E.
# 用法: [E2E_INSTALL_BROWSER=1] bash scripts/test/e2e.sh
# 说明: 需要宿主机 Node, Maven, JDK 8, MySQL 8 和对象存储; Playwright 会自动调用 e2e-server.sh.
set -euo pipefail

cd "$(dirname "$0")/../.."

if [ ! -d web/node_modules ]; then
  echo "web/node_modules not found, run: cd web && npm ci"
  exit 1
fi

if [ "${E2E_INSTALL_BROWSER:-0}" = "1" ]; then
  echo "[e2e] installing Playwright Chromium"
  (cd web && npx playwright install chromium)
fi

echo "[e2e] building frontend and running Playwright"
(cd web && npm run e2e)
