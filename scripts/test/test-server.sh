#!/usr/bin/env bash
# 运行自动化测试的入口 (Linux 测试服务器和 macOS 都可用). 只依赖 Docker, 不需要本机 JDK, Node, MySQL 或浏览器.
# 用法: bash scripts/test/test-server.sh
# 只跑一部分: bash scripts/test/test-server.sh backend-test (或 web-test, e2e)
# 可放进 cron 或 systemd timer; 使用 mkdir 原子锁防止上一次测试没结束时重复启动.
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
