#!/usr/bin/env bash
# 作用: 测试服务器的自动化测试入口, 调用 docker-test.sh, 并加日志和防重入锁.
# 用法: bash scripts/test/test-server.sh [backend-test|web-test|e2e ...]
# 说明: 只依赖 Docker (Linux/macOS 可用); 用 mkdir 原子锁防止重复运行;
#       日志写到 logs/test-server-*.log, 自动清理 60 天前日志; 可放进 cron/systemd timer.
set -euo pipefail

cd "$(dirname "$0")/../.."

mkdir -p logs
# 自清理: 只保留最近 60 天的测试入口日志, 不依赖额外的 cron
find logs -type f -name 'test-server-*.log' -mtime +60 -exec rm -f {} +
log_file="logs/test-server-$(date +%Y%m%d-%H%M%S).log"

lock_dir="${TMPDIR:-/tmp}/hr-manager-test-server.lock"
if ! mkdir "$lock_dir" 2>/dev/null; then
  if [ -f "$lock_dir/pid" ] && kill -0 "$(cat "$lock_dir/pid")" 2>/dev/null; then
    echo "[test-server] another test run is in progress, skip"
    exit 0
  fi
  rm -rf "$lock_dir"
  if ! mkdir "$lock_dir" 2>/dev/null; then
    echo "[test-server] another test run is in progress, skip"
    exit 0
  fi
fi
echo "$$" > "$lock_dir/pid"
trap 'rm -rf "$lock_dir"' EXIT

echo "[test-server] start $(date '+%Y-%m-%d %H:%M:%S') log=$log_file"
if bash scripts/test/docker-test.sh "$@" 2>&1 | tee -a "$log_file"; then
  echo "[test-server] passed $(date '+%Y-%m-%d %H:%M:%S')" | tee -a "$log_file"
else
  status=$?
  echo "[test-server] failed $(date '+%Y-%m-%d %H:%M:%S')" | tee -a "$log_file"
  exit "$status"
fi
