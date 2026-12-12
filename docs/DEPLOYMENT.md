# 部署与运维

生产环境是纯内网, 镜像从内网 Harbor 拉取. 本文是上线前的检查清单和待决策事项; 监控细节见 [MONITORING.md](MONITORING.md).

## 1. 组件

| 组件 | 形态 | 必需 | 说明 |
|---|---|---|---|
| 后端 | jar (含前端静态文件) | 是 | prod profile, 业务端口 8080, 管理端口 8081 |
| MySQL 8 | 独立部署 | 是 | 业务数据, Flyway 自动迁移 |
| 对象存储 | `pgsty/silo` (S3 协议) | 是 | 自建, 存签名和上传原件, 见 `ops/storage` |
| Prometheus + Grafana | 容器 | 建议 | `ops/monitoring`, 指标和看板 |
| node-exporter, mysqld-exporter | 容器 | 建议 | 磁盘, 内存, MySQL 监控, `COMPOSE_PROFILES=deps` |
| Loki + Alloy | 容器 | 可选 | 日志集中, `COMPOSE_PROFILES=logs` |
| 反向代理 | Nginx 等 | 建议 | HTTPS, 挡住管理端口 |

本机一条命令起对象存储和监控: `bash scripts/ops.sh up|down|status`. 容器都不自动重启.

## 2. 环境变量

| 变量 | 用途 |
|---|---|
| `HRMS_DB_HOST` `HRMS_DB_PORT` `HRMS_DB_NAME` `HRMS_DB_USERNAME` `HRMS_DB_PASSWORD` | MySQL 连接 |
| `HRMS_S3_ENDPOINT` `HRMS_S3_ACCESS_KEY` `HRMS_S3_SECRET_KEY` `HRMS_S3_BUCKET` `HRMS_S3_REGION` | 对象存储, 缺密钥时应用拒绝启动 |
| `HRMS_MANAGEMENT_PORT` | 管理端口, 默认 8081 |
| `HRMS_LOG_DIR` | 日志目录, 默认 `logs` |
| `HRMS_WECOM_ENABLED` | 企微消息开关, 默认 false |
| `HRMS_IMAGE_REGISTRY` | 镜像前缀, 如 `harbor.example.com/proxy/` |

## 3. 上线检查清单

- [ ] 把用到的镜像推到 Harbor: `prom/prometheus`, `grafana/grafana`, `pgsty/silo`, 以及按需的 `prom/node-exporter`, `prom/mysqld-exporter`, `grafana/loki`, `grafana/alloy`; 版本见各 compose 文件.
- [ ] 设置 `HRMS_IMAGE_REGISTRY`, 在 `ops/monitoring/.env` 和 `ops/storage/.env`.
- [ ] 管理端口 8081 只对监控机开放 (防火墙或反向代理不转发).
- [ ] `ops/monitoring/targets.yml` 改成应用服务器内网地址 `<host>:8081`.
- [ ] Grafana 管理员密码已设置; `HRMS_MONITORING_BIND` 按需改成内网地址, 不要对外.
- [ ] MySQL 建只读监控账号, 填 `ops/monitoring/mysqld-exporter.cnf`.
- [ ] 日志目录有足够空间 (滚动上限 5GB), Alloy 挂载同一目录.
- [ ] MySQL 备份已加入定时任务并做过一次恢复演练 (见第 4 节).
- [ ] 对象存储的备份方案已定 (见第 5 节待决策).
- [ ] 反向代理配置 HTTPS, 只转发 8080.
- [ ] 磁盘规划: Prometheus 90 天, Loki 30 天, 备份 14 天, 都可调, 见各配置.

## 4. MySQL 备份与恢复

```bash
# 备份, 沿用应用的 DB_* 环境变量; 默认写到 backups/, 保留 14 天
bash scripts/backup-mysql.sh

# cron 示例: 每天 02:30
30 2 * * * cd /opt/hr-manager-sys && HRMS_DB_PASSWORD=... bash scripts/backup-mysql.sh >> /var/log/hr-backup.log 2>&1

# 恢复到新库
gunzip -c backups/hr_manager-20261210-023000.sql.gz | mysql -h <host> -u <user> -p <库名>
```

备份文件和 MySQL 不要放在同一块磁盘, 定期拷到另一台机器.

## 5. 待决策

这些不影响现有功能, 上线前需要定. 每项给了倾向, 可以直接改.

1. **对象存储备份**: 签名和原件丢了无法恢复. 倾向: 每天用 `mc mirror` 同步到另一台机器的目录或另一个实例. 还没做.
2. **告警通知渠道**: 倾向企微群机器人, 等有企业微信环境再做 (见 MONITORING.md 的 TODO). 没有企微时的备选是邮件, 需要内网 SMTP.
3. **反向代理和证书**: 倾向 Nginx, 内网 CA 签发证书. 需要确认内网是否已有统一入口.
4. **保留期**: Prometheus 90 天, Loki 30 天, 备份 14 天, 日志文件 30 天. 都是默认值, 按磁盘和合规要求调整.
5. **是否上日志集中 (Loki)**: 单台应用服务器时登录看文件也够用; 多台或不想登录服务器时再启用. 配置已就绪.
6. **MySQL 高可用**: 现在假设单实例加备份. 要不要主从, 取决于对停机时间的容忍度.
7. **监控自身无高可用**: Prometheus 和 Grafana 单实例, 且不自动重启, 挂了需要人发现. 可接受则维持现状.
8. **Spring Boot 2.7 已结束开源支持**: 要不要升到 4.x (需要 JDK 17, `javax` 改 `jakarta`), 是一次独立的升级工作, 不带来新业务功能.
9. **第三方对象存储 `pgsty/silo` 上线前评估**: 社区维护的 MinIO 分支, 评估许可证, 维护活跃度, 是否要换成别的 S3 实现.
10. **链路追踪**: 单体暂不做. 日志已预留 `trace_id`; 拆成多服务时用 OpenTelemetry Java Agent + Collector + Tempo.
