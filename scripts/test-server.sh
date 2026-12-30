#!/usr/bin/env bash
# Linux 测试服务器上运行自动化测试的入口. 只依赖 Docker, 不需要本机 JDK, Node, MySQL 或浏览器.
# 用法: bash scripts/test-server.sh
# 只跑一部分: bash scripts/test-server.sh backend-test (或 web-test, e2e)
# 可放进 cron 或 systemd timer; 内置 flock 防止上一次测试没结束时重复启动.
set -euo pipefail

cd "$(dirname "$0")/.."

mkdir -p logs
# 自清理: 只保留最近 60 天的测试入口日志, 不依赖额外的 cron
find logs -maxdepth 1 -type f -name 'test-server-*.log' -mtime +60 -delete
log_file="logs/test-server-$(date +%Y%m%d-%H%M%S).log"
lock_file="/tmp/hr-manager-test-server.lock"

exec 9>"$lock_file"
if ! flock -n 9; then
  echo "[test-server] another test run is in progress, skip"
  exit 0
fi

echo "[test-server] start $(date '+%Y-%m-%d %H:%M:%S') log=$log_file"
if bash scripts/docker-test.sh "$@" 2>&1 | tee -a "$log_file"; then
  echo "[test-server] passed $(date '+%Y-%m-%d %H:%M:%S')" | tee -a "$log_file"
else
  status=$?
  echo "[test-server] failed $(date '+%Y-%m-%d %H:%M:%S')" | tee -a "$log_file"
  exit "$status"
fi
