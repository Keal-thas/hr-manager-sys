# MySQL 监控 (可选)

**可选部分, 低优先级.** 只监控 MySQL 可用性和连接数. 属于数据库/DBA 职责, 公司已有数据库监控时不需要它.

| 组件 | 看什么 |
|---|---|
| mysqld-exporter | MySQL 是否可用, 连接数 |

应用自己的连接池指标在 `ops/monitoring` 主体监控里, 不在这里. 宿主机监控单独放在 `ops/host-monitoring`.

## 启动

只支持 Linux. 先按 `mysqld-exporter.cnf.example` 建监控账号并生成同目录的 `mysqld-exporter.cnf` (不入库), 然后执行:

```bash
bash ops/mysql-monitoring/up.sh
```

停止用 `bash scripts/ops/ops.sh down`, 或者:

```bash
docker compose -f ops/monitoring/docker-compose.yml -f ops/mysql-monitoring/docker-compose.yml down --remove-orphans
```

如果同时启用了宿主机监控, 先启动 mysql 再启动 host 时会自动保留已有的 mysql 配置.

## 尚未做 / 未验证

- 没有在真实 Linux 服务器上验证过, 上线时确认 exporter 能连到真实 MySQL.
- 告警目前只显示在 Prometheus 页面上, 没有通知 (见 `docs/MONITORING.md`).
