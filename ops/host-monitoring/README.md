# 宿主机监控 (可选)

**可选部分, 低优先级.** 只监控服务器磁盘, 内存, CPU. 属于基础设施/运维职责, 公司已有服务器监控时不需要它.

| 组件 | 看什么 |
|---|---|
| node-exporter | 服务器磁盘, 内存, CPU |

应用自己的连接池指标在 `ops/monitoring` 主体监控里, 不在这里. MySQL 监控单独放在 `ops/mysql-monitoring`.

## 启动

只支持 Linux, 先按需要启动主体监控, 然后执行:

```bash
bash ops/host-monitoring/up.sh
```

停止用 `bash scripts/ops/ops.sh down`, 或者:

```bash
docker compose -f ops/monitoring/docker-compose.yml -f ops/host-monitoring/docker-compose.yml down --remove-orphans
```

如果同时启用了 MySQL 监控, 先启动 host 再启动 mysql 时会自动保留已有的 host 配置.

## 尚未做 / 未验证

- 只在运行监控的那台机器上装了 node-exporter. 其他服务器要各装一个, 并把地址加到 `prometheus-jobs.yml`.
- 没有在真实 Linux 服务器上验证过, 上线时确认单独挂载的数据盘有指标.
- 告警目前只显示在 Prometheus 页面上, 没有通知 (见 `docs/MONITORING.md`).
