# 部署与运维

生产环境是纯内网, 支持两种部署方式: Docker 部署 (`ops/prod`) 和无容器部署 (jar + Nginx). 镜像和发布产物从内网 Harbor / Release 获取. 本文是上线前的检查清单和待决策事项; 监控细节见 [MONITORING.md](MONITORING.md).

## 1. 组件

| 组件 | 形态 | 必需 | 说明 |
|---|---|---|---|
| 后端 | jar (无容器) 或 Docker 镜像 (Docker 部署) | 是 | prod profile, 端口 8080 (业务 + Actuator 共用) |
| 前端 | 静态文件 `web/dist` 或 Docker 镜像 | 是 | 由 Nginx (宿主机或 web 容器) 提供, 与后端分开发布, 见 ADR-020 |
| MySQL 8 | 独立部署 (无容器) 或 prod compose 内置 | 是 | 业务数据, Flyway 自动迁移 |
| 对象存储 | `pgsty/silo` (S3 协议) | 是 | 自建, 存签名和上传原件, 见 `ops/storage` / `ops/prod` |
| Prometheus + Grafana | 容器 | 建议 | `ops/monitoring`, 指标和看板 |
| node-exporter, mysqld-exporter | 容器 | 可选 (低优先级) | 磁盘, 内存, MySQL 监控, 分别见 `ops/host-monitoring` 和 `ops/mysql-monitoring` |
| Loki + Alloy | 容器 | 可选 | 日志集中, `COMPOSE_PROFILES=logs` |
| 反向代理 / 负载均衡 | Nginx 等 | 是 | 提供前端静态文件, `/api` 转发到至少两台应用, HTTPS, 屏蔽 `/actuator/**`. 示例 `ops/nginx/hr-manager.conf.example` |

本机一条命令起对象存储和监控: `bash scripts/ops/ops.sh up|down|status`. 容器都不自动重启.

### 1.1 Docker 部署

`ops/prod/docker-compose.yml` 是一个单机参考栈, 包含:

```text
mysql     MySQL 8, 数据卷持久化
storage   pgsty/silo, 对象存储
backend   Spring Boot prod 镜像, 端口 8080
web       Nginx 镜像, 提供 web/dist 并反代 /api
```

镜像由仓库里的 Dockerfile 构建:

```text
ops/prod/backend.Dockerfile   Maven 阶段打包, JRE 8 阶段运行 jar
ops/prod/web.Dockerfile       Node 阶段构建 web/dist, Nginx 阶段提供页面
```

首次使用:

```bash
cp ops/prod/.env.example ops/prod/.env
# 修改 ops/prod/.env 里的数据库密码和 S3 密钥
docker compose -f ops/prod/docker-compose.yml up -d --build
```

也可以先在 `ops/prod/.env` 把 `HRMS_BACKEND_IMAGE` / `HRMS_WEB_IMAGE` 设成 Harbor 镜像地址, 构建并推送到内网 Harbor, 再到目标机器 `pull` 和启动:

```bash
docker compose -f ops/prod/docker-compose.yml build
docker compose -f ops/prod/docker-compose.yml push
```

说明:

- `web` 默认绑定宿主机 `80`, 可用 `HRMS_HTTP_PORT` 改; `backend` 和 `mysql` 默认只绑 `127.0.0.1` 的 `8080` / `13306`, 供本机监控和备份使用.
- Nginx 配置是 `ops/nginx/hr-manager.docker.conf`; Swagger 和 Actuator 仅内网可访问, 对外网关必须屏蔽相关路径.
- 这是单机参考部署; 多实例/高可用部署请把 MySQL 和 S3 换成独立实例, 并在前面放负载均衡, 多个 `backend` 实例连接同一套外部服务.
- 首次管理员按生产约定用 SQL 创建, 不启用种子数据.

### 1.2 无容器部署

无容器方式直接运行发布产物:

```bash
mvn clean -DskipTests package
cd web && npm ci && npm run build && cd ..
java -jar target/hr-manager-sys-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

前端把 `web/dist` 解压到 Nginx 静态目录, Nginx 配置参考 `ops/nginx/hr-manager.conf.example`; MySQL 和对象存储使用独立部署的服务. 多实例部署时启动多个 jar 实例, Nginx upstream 指向各实例的 8080.

## 2. 环境变量

| 变量 | 用途 |
|---|---|
| `HRMS_DB_HOST` `HRMS_DB_PORT` `HRMS_DB_NAME` `HRMS_DB_USERNAME` `HRMS_DB_PASSWORD` | MySQL 连接 |
| `HRMS_S3_ENDPOINT` `HRMS_S3_ACCESS_KEY` `HRMS_S3_SECRET_KEY` `HRMS_S3_BUCKET` `HRMS_S3_REGION` | 对象存储, 缺密钥时应用拒绝启动 |
| `HRMS_LOG_DIR` | 日志目录, 默认 `logs` |
| `HRMS_WECOM_ENABLED` | 企微消息开关, 默认 false; 对应 `hrms.feature.wecom-enabled` |
| `HRMS_ATTENDANCE_MONTH_SELECTABLE` | 员工端我的考勤是否可选年月, 默认 false; 对应 `hrms.feature.attendance-month-selectable` |
| `HRMS_IMAGE_REGISTRY` | 镜像前缀, 如 `harbor.example.com/proxy/` |
| `HRMS_HTTP_PORT` / `HRMS_BACKEND_BIND` / `HRMS_BACKEND_PORT` / `HRMS_MYSQL_PORT` | Docker 部署宿主机端口和绑定地址 |
| `HRMS_BACKEND_IMAGE` / `HRMS_WEB_IMAGE` | Docker 部署使用的应用镜像, 默认本地构建并打 tag |

## 3. 多实例部署

至少两台应用服务器, 前面放负载均衡:

- 不需要粘性会话: 会话存数据库 (ADR-017).
- 文件在对象存储, 数据在 MySQL, 应用本身无状态.
- 异步任务用数据库任务表, 多实例靠 `SKIP LOCKED` 不重复处理 (ADR-018, 不引入消息队列).
- 其他定时任务要加分布式锁 (数据库锁表或 ShedLock), 只让一个实例执行.
- 监控的 `targets.yml` 列出所有实例; 每台各自采集自己的日志.
- 滚动升级时新旧版本短暂共存, 数据库迁移要向前兼容 (先加列再改代码, 不要先删列).
- 首次部署用 SQL 创建第一个管理员, 后续用户通过系统管理页面创建 (不实施 ADR-019 初始化命令).

## 4. 上线检查清单

- [ ] 根据部署方式准备镜像或产物: 无容器方式准备 release 的 jar + 前端 tar; Docker 方式把 `hr-manager-backend` / `hr-manager-web` 以及监控/存储镜像推到 Harbor: `prom/prometheus`, `grafana/grafana`, `pgsty/silo`, 以及按需的 `grafana/loki`, `grafana/alloy`, `prom/node-exporter`, `prom/mysqld-exporter`; 版本见各 compose 文件和 `ops/prod/.env.example`.
- [ ] 设置 `HRMS_IMAGE_REGISTRY`, 在 `ops/monitoring/.env` 和 `ops/storage/.env`.
- [ ] Actuator 与业务共用 8080, 仅内网可达即可; 对外网关必须屏蔽 `/actuator/**`.
- [ ] `ops/monitoring/targets.yml` 改成应用服务器内网地址 `<host>:8080`.
- [ ] Grafana 管理员密码已设置; `HRMS_MONITORING_BIND` 按需改成内网地址, 不要对外.
- [ ] 日志目录有足够空间 (滚动上限 5GB), Alloy 挂载同一目录.
- [ ] MySQL 备份已加入定时任务并做过一次恢复演练 (见第 5 节).
- [ ] 对象存储的备份方案已定 (见第 6 节待决策).
- [ ] 前端静态文件解压到 Nginx 的静态目录 (`root`) 或启动 `ops/prod` 的 web 容器; 无容器方式参考 `ops/nginx/hr-manager.conf.example`, Docker 方式使用 `ops/nginx/hr-manager.docker.conf`.
- [ ] 反向代理配置 HTTPS, `/api` 只转发 8080, 超时按 [TIMEOUTS.md](TIMEOUTS.md) (读超时 300 秒, 大于批量操作的 180 秒); 对外网关额外屏蔽 `/actuator/**`, `/swagger-ui*`, `/v3/api-docs*`.
- [ ] 磁盘规划: Prometheus 90 天, Loki 30 天, 备份 14 天, 都可调, 见各配置.

## 5. MySQL 备份与恢复

```bash
# 备份, 沿用应用的 DB_* 环境变量; 默认写到 backups/, 保留 14 天
bash scripts/ops/backup-mysql.sh

# cron 示例: 每天 02:30
30 2 * * * cd /opt/hr-manager-sys && HRMS_DB_PASSWORD=... bash scripts/ops/backup-mysql.sh >> /var/log/hr-backup.log 2>&1

# 恢复到新库
gunzip -c backups/hr_manager-20261210-023000.sql.gz | mysql -h <host> -u <user> -p <库名>

# Docker 部署使用内置 MySQL 时, 宿主机回环端口默认 13306:
HRMS_DB_HOST=127.0.0.1 HRMS_DB_PORT=13306 HRMS_DB_USERNAME=hr_manager HRMS_DB_PASSWORD=... \
  bash scripts/ops/backup-mysql.sh
```

备份文件和 MySQL 不要放在同一块磁盘, 定期拷到另一台机器.

## 6. 待决策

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
11. **会话存储**: 已实现: 会话存数据库 (Spring Session JDBC), 不引入 Redis; 并发明显上升时再换 (ADR-017).
12. **会话超时时间**: 倾向 30 分钟无操作过期, 最长保留 8 小时.
13. **消息队列**: 已决定不引入, 用数据库任务表 (ADR-018); 将来拆服务或吞吐不足时再评估.
14. **成员初始化**: 已确认不实施 ADR-019 的一次性命令; 生产用 SQL 创建第一个管理员, 后续用户通过系统管理页面创建.
15. **企业微信小程序如何访问接口**: 小程序跑在员工手机上, 系统在纯内网. 选项: (a) 在网关对外暴露员工端接口的子集 (HTTPS, 受信任证书, 限流, 只开放 `/api/external/**` 这层员工自助接口), 管理端 `/api/internal/**` 仍只在内网; (b) 员工必须连公司 VPN 或内网 WiFi, 体验较差; (c) 企业微信提供的内网访问方案 (没有核对). 倾向 (a), 但需要网络和安全团队确认, 并确认域名, 证书, 备案要求.
16. **负载均衡和网关的情况**: 先了解有没有负载均衡, CDN 或其他代理, 以及内外网入口能否分开, 再设计对外网关, 见 7.1.
17. **H5 和小程序是否都要做**: 当前员工端实现为 H5 手机页, 原 `miniapp/` 原型已删除. 需求里同时出现"企微工作台员工自助小程序"和"企微 H5 员工页面 (适配手机企微和 PC 企微)". 需要向需求方确认是否还需要企微小程序.


## 低优先级

记下来, 有空再做, 不影响上线.

- **宿主机监控** (`ops/host-monitoring`, 可选): 先问运维公司是否已有服务器监控, 有就不需要. 要用的话: 每台服务器各装一个 node-exporter, 在真实 Linux 上确认数据盘有指标.
- **MySQL 监控** (`ops/mysql-monitoring`, 可选): 先问 DBA 是否已有数据库监控, 有就不需要. 要用的话: 按 `mysqld-exporter.cnf.example` 建只读监控账号并生成配置.

## 7. 网络暴露面

后端不整体暴露. 接口按访问范围分层 (ADR-021): `/api/external/**` 外网和内网都可访问, `/api/internal/**` 仅内网访问. 暴露面仍由网关白名单兜底:

| 路径 | 用途 | 内网网页 | 对外 (供企微小程序) |
|---|---|---|---|
| `/api/external/**` | 员工自助: `/api/external/my/**` (考勤, 消息, 资料), `/api/external/attendance/columns`, `/api/external/auth/wecom-*`, `/api/external/auth/me`, `/api/external/auth/login-options` | 是 | 是 |
| `/api/external/auth/password-login` | 外网工号密码登录, 默认关闭; 仅 `HRMS_WECOM_EXTERNAL_PASSWORD_LOGIN_ENABLED=true` 时可用 | 是 | 开关打开时可用 |
| `/api/internal/**` | 仅内网: `/api/internal/admin/**` (管理端), `/api/internal/auth/login`, `/api/internal/auth/logout`, `/api/internal/auth/change-password`, `/api/internal/dashboard`, `/api/internal/menus` | 是 | **否** |
| `/api/health` | 存活探针 | 是 | **否**, 不经过对外网关 |
| `/internal/`, `/internal/assets/**` | 管理端页面和静态资源 (`web/dist/internal/`) | 是 | **否** |
| `/external/`, `/external/assets/**` | 员工手机页和静态资源 (`web/dist/external/`) | 是 | 是 |
| `/actuator/**` (与业务共用 8080) | 监控 | 内网所有人可访问 | **否**, 对外网关屏蔽 |
| 接口文档 (springdoc) | 所有环境开启, 生产仅内网使用 | 是 | **否**, 对外网关屏蔽 |
| 对象存储, MySQL | 数据 | 只对应用服务器 | **否**. 签名图片走接口, 不发预签名链接 |

对外网关 (独立的 Nginx 站点或独立域名) 的做法:

- 只反代 `/api/external/**`, 托管 `/external/` 和 `/external/assets/**`, 其余路径返回 404; `/api/internal/**`, `/internal/` 和 `/internal/assets/**` 在这个站点上根本不存在. 内网 `/` 重定向到 `/internal/`.
- HTTPS, 受信任证书; 限流 (按 IP 和按令牌); 请求体上限调小 (签名图片以外的接口 64k, 确认签名 1m).
- 纵深防御: 令牌带渠道标记, 后端对小程序渠道的会话直接拒绝 `/api/internal/admin/**`, 即使网关配置出错也不会越权 (待做).
- 只开放员工自助接口, 所以即使被攻破, 能读到的也是单个员工自己的数据范围, 而不是全员数据.

出站 (应用服务器访问企业微信) 也要放行:

- 应用服务器要能访问企业微信的 HTTPS 接口 (现有的消息推送已经需要).
- 企业微信自建应用通常要求配置"企业可信 IP"; 服务器要有固定的出口地址并登记进去, 否则调用会被拒绝 (我记得是 60020 错误码, 未核对).

目前没有企业微信主动回调我们的需求, 所以没有入站的回调地址要暴露; 将来做消息回调或事件回调时, 需要单独暴露一个带签名校验的回调路径.

### 7.1 待了解后再做: 网关和负载均衡

内外网隔离要依赖网关和负载均衡的实际情况, 目前还没有了解, 先记录要点, 了解后再设计和落地:

- **前面有没有负载均衡, CDN 或别的代理**: 决定网关能不能拿到用户的真实 IP. 有代理时, Nginx 需要用 `set_real_ip_from` 指定可信代理, 否则按 IP 的 `allow/deny` 会失效甚至全部放行; `X-Forwarded-For` 可以伪造, 不能直接信.
- **能不能给内外网分开的入口**: 首选是独立入口 (内网 Nginx 只绑内网地址, 对外网关在 DMZ), 路径白名单和来源 IP 限制是第二, 第三道防线, 不是主要手段.
- **防火墙和域名由谁管理**: 对外域名, 证书, 防火墙规则, 固定出口 IP (企业可信 IP) 都需要对应团队配合.
- **路径约定**: `/api/external/**` 外网和内网都可访问, `/api/internal/**` 仅内网访问, 见 ADR-021; 新增接口先确定属于哪一层, 对外网关仍然只白名单 `/api/external/**`.
- **对外一律白名单**: 其余路径返回 404, 新增接口默认只在内网.
- 了解完成后需要补: 对外网关的 Nginx 示例 (`ops/nginx`), 令牌渠道标记和后端对小程序会话拒绝 `/api/internal/**` 的实现.

