# 监控与指标

## 1. 范围

本项目的监控只包含技术指标:

```text
HTTP 请求
JVM
进程和系统
Druid 连接池
应用健康检查
```

不包含业务健康指标.

原因:

- 业务指标必须在业务事件发生处主动埋点
- 埋点会让 service 依赖 metrics, 业务逻辑和监控耦合
- 业务指标口径变化快, 容易污染监控链路
- 当前阶段没有独立 exporter, 不适合把业务数据放进 Prometheus

业务健康如果需要, 后续用独立只读 exporter 或日志平台实现, 不写进业务 service.

## 2. 技术方案

```text
Spring Boot Actuator
Micrometer
micrometer-registry-prometheus
Prometheus
Grafana
```

- Actuator 暴露监控端点
- Micrometer 在进程内维护 meter
- Prometheus registry 输出 Prometheus 文本格式
- Prometheus 每 15 秒拉取一次
- Grafana 查询 Prometheus

这是 pull 模型, 应用不主动 push.

依赖:

```text
spring-boot-starter-actuator
micrometer-registry-prometheus
```

业务代码不感知这些依赖.

## 3. 端点

本地默认与业务共用端口 `8080`; `prod` profile 单独使用管理端口 `8081` (环境变量 `HRMS_MANAGEMENT_PORT`):

```text
GET /actuator/health       健康检查
GET /actuator/info         应用名, 描述, 版本
GET /actuator/metrics      指标目录
GET /actuator/prometheus   Prometheus 文本格式
```

`/api/health` 仍然保留, 返回 `ApiResponse`, 供简单探活使用.
Actuator 端点不经过 `/api/**` 的登录拦截器.

生产环境建议:

- 只在内网或管理网暴露 `/actuator`
- 通过反向代理限制来源 IP
- 管理端口 `8081` 默认监听所有网卡, 用防火墙限制只对监控系统开放; 也可用 `MANAGEMENT_SERVER_ADDRESS` 指定监听地址
- 不要把 `/actuator/prometheus` 暴露到公网

## 4. 自动采集的指标

### 4.1 HTTP

由 Spring MVC metrics filter 自动记录:

```text
http_server_requests_seconds_count
http_server_requests_seconds_sum
http_server_requests_seconds_bucket
```

标签:

```text
method
uri
status
outcome
exception
```

`uri` 是固定路径, 例如 `/api/my/attendance/detail`; ID 在查询参数里, 不进标签, 不会造成高基数.

`application="hr-manager-sys"` 是公共标签, 在 `application.yml` 配置:

```yaml
management:
  metrics:
    tags:
      application: hr-manager-sys
```

P95/P99 依赖直方图桶:

```yaml
management:
  metrics:
    distribution:
      percentiles-histogram:
        http.server.requests: true
```

没有这个配置时, Prometheus 里只有 count/sum, 不能计算分位数.

### 4.2 JVM

由 Spring Boot 自动注册:

```text
jvm_memory_used_bytes
jvm_memory_max_bytes
jvm_gc_pause_seconds
jvm_threads_live_threads
jvm_classes_loaded_classes
```

### 4.3 进程和系统

```text
process_cpu_usage
process_uptime_seconds
system_cpu_usage
system_load_average_1m
```

### 4.4 连接池

`DruidMetricsConfig` 把 Druid 连接池状态注册为 Micrometer gauge:

```text
druid_connections_active
druid_connections_idle
druid_connections_max
druid_connections_pending
druid_connections_create
druid_connections_destroy
```

这些指标只读, 只反映连接池技术状态.

## 5. 本地验证

```bash
mvn spring-boot:run
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/prometheus | grep http_server_requests
```

确认没有业务指标:

```bash
curl -s http://localhost:8080/actuator/prometheus | grep hr_business || echo "no business metrics"
```

## 6. Prometheus + Grafana

全部自建, 只需要内网, 不依赖任何云服务.

启动:

```bash
bash scripts/monitoring.sh
```

脚本首次运行生成 `ops/monitoring/.env` (随机 Grafana 密码, 不入库), 启动后等待就绪. 访问:

```text
Prometheus   http://127.0.0.1:9090
Grafana      http://127.0.0.1:3000   账号 admin, 密码见 ops/monitoring/.env
```

数据存储:

- 指标在应用进程内存里, 重启归零; Prometheus 每 15 秒拉取并写入自己的硬盘 (命名卷 `prometheus-data`), 历史和趋势靠它.
- 端口冲突时在 `ops/monitoring/.env` 加 `HRMS_PROMETHEUS_PORT=` / `HRMS_GRAFANA_PORT=` (默认 9090 / 3000).
- 默认保留 90 天, `HRMS_PROM_RETENTION` 修改, 例如 `HRMS_PROM_RETENTION=180d`.
- Grafana 的设置在命名卷 `grafana-data`. 容器重建不丢数据, 删卷才会清空.
- 不把指标写进业务 MySQL: 重启后的计数器归零要自己处理, 数据量大, 且监控写入会和业务争用同一个库.

监听地址:

- 默认只绑本机. 要让内网其他机器访问, 在 `ops/monitoring/.env` 加 `HRMS_MONITORING_BIND=0.0.0.0`, 并用防火墙限制来源.

被监控的应用在 `ops/monitoring/targets.yml`, 修改后自动生效:

```yaml
- targets:
    - 10.0.0.12:8081      # prod profile 的管理端口
  labels:
    application: hr-manager-sys
```

Grafana 自动加载 `ops/monitoring/grafana/dashboards/hr-manager-technical.json`, 其中包含按 uri 的请求速率, 最慢的 10 个接口 (P95), 近 1 小时出现 5xx 的接口.

### 6.1 依赖监控和镜像仓库

主机和 MySQL 的监控默认不启动, 需要时:

```bash
cp ops/monitoring/mysqld-exporter.cnf.example ops/monitoring/mysqld-exporter.cnf   # 填 MySQL 监控账号, 不入库
COMPOSE_PROFILES=deps bash scripts/monitoring.sh
```

- `node-exporter` 采集所在主机的磁盘, 内存, CPU. 在 Linux 服务器上才有意义; 挂载默认带 `rslave` (单独挂载的数据盘也能统计), Docker Desktop 不支持, `scripts/monitoring.sh` 在非 Linux 上自动改成 `ro`, 不用脚本直接 `docker compose up` 时要设 `HRMS_HOST_MOUNT_MODE=ro`; Docker Desktop (Mac) 里看到的是虚拟机, 且宿主机网络在虚拟机里, Prometheus 连不上它, `hr-node` 目标会一直 down, 本机开发可忽略; 已验证 Alloy 采集 JSON 日志 (level, trace_id 可查) 和 mysqld-exporter (`mysql_up`=1) 正常.
- `mysqld-exporter` 用只读账号连 MySQL, 账号建法见 `mysqld-exporter.cnf.example`.
- 没启动时对应 job 显示 down, 相关告警会触发, 本机开发可忽略.

内网用 Harbor 等私有仓库时, 在 `ops/monitoring/.env` (对象存储在 `ops/storage/.env`) 设置镜像前缀, 末尾带斜杠:

```text
HRMS_IMAGE_REGISTRY=harbor.example.com/proxy/
```

默认从 Docker Hub 拉取.

## 7. 告警规则

`ops/monitoring/alert-rules.yml`:

| 告警 | 条件 | 级别 |
|---|---|---|
| `AppDown` | Prometheus 抓取失败 2 分钟 | critical |
| `HighHttp5xxRate` | 5 分钟 5xx 比例 > 5% | warning |
| `HighP95Latency` | P95 > 1.5s 持续 10 分钟 | warning |
| `HighProcessCpu` | 进程 CPU > 85% 持续 10 分钟 | warning |
| `DruidPoolSaturation` | pending > 5 或 active/max > 90% | warning |
| `HostDiskAlmostFull` | 任一分区剩余 < 15% 持续 10 分钟 | warning |
| `HostMemoryLow` | 可用内存 < 10% 持续 10 分钟 | warning |
| `MysqlDown` | exporter 连不上 MySQL 或抓取失败 2 分钟 | critical |
| `MysqlTooManyConnections` | 连接数 > max_connections 的 80% | warning |
| `NodeExporterDown` | 主机指标抓取失败 5 分钟 | warning |

后 5 条依赖 exporter, 见 6.1.
告警阈值是演示值, 生产按实际流量调整.

**TODO: 告警通知.** 现在规则触发后只在 Prometheus 界面显示, 没有人会收到消息. 计划接 Alertmanager, 发到企微群机器人 (需要一个转换 webhook 格式的小服务, webhook 地址放不入库的 `.env`). 暂缓原因: 还没有企业微信环境可测, 申请到后再做. 注意通知链路必须独立于业务后端, 否则后端挂了就发不出来.

### 6.2 应用日志

**格式** (配置在 `src/main/resources/logback-spring.xml`, 决策见 ADR-016):

- **所有环境默认 JSON**, 每条日志一行, 开发和生产格式一致, 采集和排查的方式也一致. 字段: `@timestamp`, `level`, `message`, `logger_name`, `thread_name`, `trace_id`, `app`, 有异常时多一个 `stack_trace`. 堆栈限制 30 层并折叠框架内部帧.
- prod 除了控制台, 还写滚动文件, 见下文.
- 格式由配置项 `hrms.log.format` 决定 (环境变量 `HRMS_LOG_FORMAT`, `json` 或 `text`), 与运行环境无关. 本地想临时看文本时设 `HRMS_LOG_FORMAT=text`, 日志级别后面带 `[trace_id]`, 例如 `INFO [0af7...] 17623 --- ...`. 文本格式只输出控制台, 不写文件, 不要用于需要日志采集的环境.

看 JSON 日志可以用 `jq`:

```bash
# 开发时从控制台管道, 服务器上读文件
tail -f logs/hr-manager.log | jq -r '[.["@timestamp"], .level, .trace_id, .message] | @tsv'
grep '"level":"ERROR"' logs/hr-manager.log | jq .
```

**trace_id**: `RequestLogFilter` 给每个 `/api` 请求生成 (32 位十六进制), 写进日志 MDC 和响应头 `X-Trace-Id`. 用户反馈问题时让他给出这个值, 可以串起这次请求的全部日志. 请求带标准头 `traceparent` 时沿用其中的 trace id; 将来接入 OpenTelemetry Agent 后由 Agent 注入同名字段, 过滤器会沿用, 日志格式不用改.

**记录什么**:

| 来源 | 内容 |
|---|---|
| logger `audit` | 每个 POST (写操作): 操作人工号, IP, 路径, 查询参数, 状态码, 耗时. 不记请求体, 避免带出密码和个人信息. 2xx 为 INFO, 4xx 为 WARN, 5xx 为 ERROR |
| 普通请求日志 | GET 只记失败 (>= 400) 和慢请求 (>= 1s) |
| 登录 | 成功, 失败原因 (工号不存在, 停用, 密码错误及次数), 账号锁定, 被锁拒绝, 修改密码. 只记工号, 不记密码 |
| 业务异常 | `BusinessException` 的提示, 级别 WARN |
| 未处理异常 | ERROR 带堆栈, 在 `stack_trace` 字段 |

写日志的约定见 `docs/CODING-RULES.md`.

**文件**: prod 写到 `${HRMS_LOG_DIR:logs}/hr-manager.log`, 按 100MB 和天滚动, 归档为 `.log.gz`, 保留 30 天, 总量上限 5GB. 采集只读当前的 `hr-manager.log`. 控制台输出同样是 JSON; 用 Docker 运行时记得给容器日志设上限 (`max-size`), 否则会写满磁盘.

**日志集中 (可选)**: `COMPOSE_PROFILES=logs bash scripts/monitoring.sh` 启动 Loki 和 Alloy. Alloy 读取 `HRMS_LOG_DIR` (默认仓库根目录的 `logs`) 下的 `*.log`, 推给 Loki, 保留 30 天; Grafana 里选 Loki 数据源, 查询示例:

```text
{app="hr-manager-sys", level="ERROR"}
{app="hr-manager-sys"} | json | logger_name="audit"
{app="hr-manager-sys"} | trace_id="trace_id 的值"
```

Loki 和 Grafana 数据源已在本机验证; Alloy 读文件那段配置还没有真实运行过 (需要拉 `grafana/alloy` 镜像).

## 8. 排障

应用启动失败或没有指标:

```text
1. /actuator 是否 404
2. application.yml 是否暴露 prometheus
3. micrometer-registry-prometheus 是否在 classpath
4. Prometheus targets 页面是否 UP
5. 容器内是否能访问 host.docker.internal:8080
```

Prometheus 目标不健康:

```bash
curl http://localhost:8080/actuator/prometheus
docker compose logs prometheus
```

Grafana 没有数据:

```text
1. 检查 datasource Prometheus 是否指向 http://prometheus:9090
2. 检查 dashboard 时间范围
3. 检查指标名是否被 Prometheus 改写过
```

Micrometer 命名规则:

```text
http.server.requests   -> http_server_requests_seconds_*
jvm.memory.used        -> jvm_memory_used_bytes
```

## 9. 测试

`src/test/java/com/hrmanager/support/MonitoringApiTests.java` 覆盖:

- `/actuator/health` 为 UP
- `/actuator/prometheus` 含 HTTP, JVM, 进程指标
- `/actuator/prometheus` 不含 `hr_business`
- `/actuator/metrics` 目录可读

E2E 在 `web/e2e/03-admin.spec.js` 中直接检查 health 和 prometheus.

## 10. 后续如果要做业务健康

推荐:

```text
独立只读 exporter
  -> 定时查询数据库或日志平台
  -> 计算积压, 失败, 积压趋势
  -> 暴露独立 metrics 端点
```

不推荐:

```text
业务 service 直接注入 metrics
业务 service 为了监控加 if/else
用日志字符串正则统计业务指标
```

业务报表和审计也不进 Prometheus:

| 类型 | 用途 | 存放 |
|---|---|---|
| 技术监控 | 可用性, 性能, 容量 | Prometheus |
| 业务健康 | 流程积压, 异常趋势 | 独立 exporter, 后续再做 |
| 业务报表 | 部门确认率, 月度趋势 | SQL / 报表库 |
| 审计日志 | 谁在什么时候做了什么 | 审计表 / 日志系统 |
