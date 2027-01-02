# scripts

按用途分目录:

```text
test/  后端/前端/E2E 测试, 覆盖率与质量汇总, 本地检查
ops/   对象存储, 监控, MySQL 备份
git/   Git hooks 安装和换行检查
```

本地 Docker 开发直接用 Compose 命令, 不再包一层脚本:

```bash
docker compose -f ops/local/docker-compose.yml up -d
```

常用测试和运维命令:

```bash
bash scripts/test/docker-test.sh
bash scripts/test/test-server.sh
bash scripts/test/check.sh
bash scripts/test/agent-check.sh full
bash scripts/ops/storage.sh
bash scripts/ops/monitoring.sh
bash scripts/ops/backup-mysql.sh
bash scripts/git/install-hooks.sh
```
