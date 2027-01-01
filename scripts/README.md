# scripts

按用途分目录:

```text
dev/   本地开发环境, docker-local.sh
test/  后端/前端/E2E 测试, 覆盖率与质量汇总, 本地检查
ops/   对象存储, 监控, MySQL 备份
git/   Git hooks 安装和换行检查
```

常用命令:

```bash
bash scripts/dev/docker-local.sh up
bash scripts/test/docker-test.sh
bash scripts/test/test-server.sh
bash scripts/test/check.sh
bash scripts/test/agent-check.sh full
bash scripts/ops/storage.sh
bash scripts/ops/monitoring.sh
bash scripts/ops/backup-mysql.sh
bash scripts/git/install-hooks.sh
```
