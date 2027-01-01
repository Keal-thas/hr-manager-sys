#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/../.."

if [ ! -d web/node_modules ]; then
  echo "web/node_modules not found, run: cd web && npm ci"
  exit 1
fi

if [ ! -f web/dist/internal/index.html ]; then
  echo "[e2e] frontend build missing, building"
  (cd web && npm run build)
fi
# 后端只提供接口; E2E 让它顺便从 web/dist 提供页面, 省去单独的静态服务器
export HRMS_WEB_DIR="file:$(pwd)/web/dist/"
export HRMS_LOG_LEVEL="${HRMS_LOG_LEVEL:-warn}"

if ! command -v mysql >/dev/null 2>&1; then
  echo "[e2e] mysql client not found, cannot reset e2e schema; install the MySQL client"
  exit 1
fi

: "${HRMS_DB_HOST:=localhost}"
: "${HRMS_DB_PORT:=3306}"
: "${HRMS_DB_NAME:=hr_e2e}"
: "${HRMS_DB_USERNAME:=root}"
: "${HRMS_DB_PASSWORD:=}"
bash scripts/ops/storage.sh

echo "[e2e] resetting e2e schema"
mysql -h"$HRMS_DB_HOST" -P"$HRMS_DB_PORT" -u"$HRMS_DB_USERNAME" ${HRMS_DB_PASSWORD:+-p"$HRMS_DB_PASSWORD"} \
  -e "DROP DATABASE IF EXISTS \`$HRMS_DB_NAME\`;"

echo "[e2e] packaging backend"
mvn -B -ntp -q -DskipTests clean package

echo "[e2e] starting backend on http://127.0.0.1:18080"
exec java -jar target/hr-manager-sys-0.0.1-SNAPSHOT.jar \
  --spring.profiles.active=e2e \
  --server.port=18080
