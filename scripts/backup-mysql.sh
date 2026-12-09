#!/usr/bin/env bash
# 备份 MySQL 到压缩文件, 并删除过期备份. 建议用 cron 每天执行.
# 连接信息沿用应用的环境变量: DB_HOST DB_PORT DB_NAME DB_USERNAME DB_PASSWORD
# 可选: BACKUP_DIR (默认 backups), BACKUP_RETENTION_DAYS (默认 14)
set -euo pipefail

cd "$(dirname "$0")/.."

host=${DB_HOST:-localhost}
port=${DB_PORT:-3306}
name=${DB_NAME:-hr_manager}
user=${DB_USERNAME:-root}
dir=${BACKUP_DIR:-backups}
keep=${BACKUP_RETENTION_DAYS:-14}

mkdir -p "$dir"
chmod 700 "$dir"
stamp=$(date +%Y%m%d-%H%M%S)
tmp="$dir/.${name}-${stamp}.sql.gz.part"
out="$dir/${name}-${stamp}.sql.gz"

# 密码走环境变量, 不出现在进程参数里. --single-transaction 保证 InnoDB 一致性且不锁表.
MYSQL_PWD=${DB_PASSWORD:-} mysqldump -h "$host" -P "$port" -u "$user" \
  --single-transaction --routines --triggers --set-gtid-purged=OFF \
  --default-character-set=utf8mb4 "$name" | gzip > "$tmp"

# 管道成功才改名, 避免留下半截备份
mv "$tmp" "$out"
find "$dir" -maxdepth 1 -name "${name}-*.sql.gz" -mtime +"$keep" -delete
echo "[backup] $out ($(du -h "$out" | cut -f1)), 保留 ${keep} 天"
