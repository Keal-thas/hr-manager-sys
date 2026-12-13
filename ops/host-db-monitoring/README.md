# 宿主机和数据库监控 (可选)

**可选部分, 低优先级.** 不启动它, 应用和主体监控照常工作. 公司已有服务器监控或 DBA 在管数据库时, 不需要它.

| 组件 | 看什么 |
|---|---|
| node-exporter | 服务器磁盘, 内存, CPU |
| mysqld-exporter | MySQL 是否可用, 连接数 |

应用自己的连接池指标不在这里, 主体监控里就有.

## 启动

只支持 Linux. 先按 `mysqld-exporter.cnf.example` 建监控账号并生成 `mysqld-exporter.cnf`, 然后:

```bash
bash ops/host-db-monitoring/up.sh
```

停止用 `bash scripts/ops.sh down`. 之后单独执行 `scripts/monitoring.sh` 会让 Prometheus 不再采集这部分, 需要时重新执行 `up.sh`.

## 尚未做 / 未验证

- 只在运行监控的那台机器上装了 node-exporter. 其他服务器要各装一个, 并把地址加到 `prometheus-jobs.yml`.
- 没有在真实 Linux 服务器上验证过, 上线时确认单独挂载的数据盘有指标.
- 告警目前只显示在 Prometheus 页面上, 没有通知 (见 `docs/MONITORING.md`).
