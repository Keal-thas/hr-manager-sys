#!/usr/bin/env bash
# 作用: 用 mysqldump 备份 MySQL 为 .sql.gz, 并删除过期备份.
# 用法: HRMS_DB_PASSWORD=... bash scripts/ops/backup-mysql.sh
# 说明: 连接信息沿用 HRMS_DB_HOST/PORT/NAME/USERNAME/PASSWORD;
#       可选 HRMS_BACKUP_DIR (默认 backups), HRMS_BACKUP_RETENTION_DAYS (默认 14).
set -euo pipefail

cd "$(dirname "$0")/../.."

host=${HRMS_DB_HOST:-localhost}
port=${HRMS_DB_PORT:-3306}
name=${HRMS_DB_NAME:-hr_manager}
user=${HRMS_DB_USERNAME:-root}
dir=${HRMS_BACKUP_DIR:-backups}
keep=${HRMS_BACKUP_RETENTION_DAYS:-14}

mkdir -p "$dir"
chmod 700 "$dir"
stamp=$(date +%Y%m%d-%H%M%S)
tmp="$dir/.${name}-${stamp}.sql.gz.part"
out="$dir/${name}-${stamp}.sql.gz"

# 密码走环境变量, 不出现在进程参数里. --single-transaction 保证 InnoDB 一致性且不锁表.
MYSQL_PWD=${HRMS_DB_PASSWORD:-} mysqldump -h "$host" -P "$port" -u "$user" \
  --single-transaction --routines --triggers --set-gtid-purged=OFF \
  --default-character-set=utf8mb4 "$name" | gzip > "$tmp"

# 管道成功才改名, 避免留下半截备份
mv "$tmp" "$out"
find "$dir" -maxdepth 1 -name "${name}-*.sql.gz" -mtime +"$keep" -delete
echo "[backup] $out ($(du -h "$out" | cut -f1)), 保留 ${keep} 天"
