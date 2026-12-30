# 超时配置

所有超时都在这里列出. 部署环境是纯内网同机房, 数据库, 对象存储都很近, 正常耗时是毫秒级, 所以超时按"快速失败"设置, 不迁就慢请求. 企业微信在公网, 单独看待.

## 设计原则

1. **内层小于外层**: 数据库 < 应用请求 < 前端 < 负载均衡. 外层先放弃, 内层还在占资源是最差的情况.
2. **每个远程调用都要有超时**, 不依赖默认值 (默认值可能是无限).
3. **普通请求和批量操作分两档**: 普通 30 秒; 批量导入, 批量发送按需求允许的最长 180 秒 (实测 5000 条约 3 秒, 留足余量).
4. 所有值都可以用环境变量或配置覆盖, 默认值是上线起点, 按实际观察调整.

## 总表

| 层 | 超时 | 默认值 | 配置 | 说明 |
|---|---|---|---|---|
| 数据库连接池 | 等连接 | 3 秒 | `spring.datasource.druid.max-wait` | 20 个连接用完时, 最多等 3 秒, 否则快速失败 |
| | 连接有效性检测 | 2 秒 | `validation-query-timeout` | |
| | 回收占用过久的连接 | 300 秒 | `remove-abandoned-timeout-millis` | 必须大于最长事务 180 秒; 会在日志里记录是谁没归还 |
| JDBC | 建立连接 | 3 秒 | `HRMS_DB_CONNECT_TIMEOUT_MS` | 写在 JDBC URL |
| | 读写 (socket) | 30 秒 | `HRMS_DB_SOCKET_TIMEOUT_MS` | 单条 SQL 最长等待. 大表 DDL 迁移前临时设为 0 |
| 事务 | 默认 | 30 秒 | `spring.transaction.default-timeout` | 所有 `@Transactional` |
| | 批量操作 | 180 秒 | `TransactionTimeouts.BATCH_SECONDS` | 考勤上传, 催办, 异常清单上传, 通知发布 |
| 会话 | 无操作过期 | 30 分钟 | `HRMS_SESSION_IDLE_TIMEOUT` | `server.servlet.session.timeout` |
| | 绝对上限 | 8 小时 | `HRMS_SESSION_ABSOLUTE_TIMEOUT` | 从登录算起, 一直在操作也要重新登录 |
| | 过期清理 | 每分钟 | `spring.session.jdbc.cleanup-cron` | 读取时已按过期时间判断, 清理只是回收空间 |
| 文件 | 过期文件清理 | 每天 04:00 | `HRMS_STORAGE_CLEANUP_CRON` | 只删配置了保留天数且已到期的文件 |
| 登录锁定 | 连错 5 次 | 锁 15 分钟 | 代码常量 `AuthService` | 业务规则 |
| Tomcat | 连接超时 | 20 秒 | `server.tomcat.connection-timeout` | 接入后等待请求数据的时间 |
| 对象存储 (S3) | 建立连接 | 2 秒 | `hrms.storage.connect-timeout-ms` | |
| | 单次读写 | 30 秒 | `hrms.storage.read-timeout-ms` | 同时是单次尝试的上限 |
| | 一次调用总计 | 60 秒 | `hrms.storage.call-timeout-ms` | 含 SDK 内部重试 |
| 企业微信 (公网) | 建立连接 | 3 秒 | `hrms.wecom.connect-timeout-ms` | 公网, 比内网放宽 |
| | 读取 | 5 秒 | `hrms.wecom.read-timeout-ms` | 发送在异步线程里, 失败写发送日志 |
| 前端 | 普通请求 | 30 秒 | `web/src/shared/api.js` `REQUEST_TIMEOUT` | |
| | 批量请求 | 180 秒 | `BATCH_TIMEOUT` | 考勤上传, 催办, 异常清单上传, 通知发布, 接收人导入 |
| 上传限制 | 单文件, 单请求 | 10MB | `spring.servlet.multipart` | 不是时间, 但决定批量耗时上限 |
| 监控 | Prometheus 抓取间隔, 超时 | 15 秒, 10 秒 | `ops/monitoring/prometheus.yml` | |

## 负载均衡 / 反向代理

代理的超时必须**大于**应用的最长请求 (批量 180 秒), 否则会在应用处理完之前就被切断, 用户看到 502 或 504, 而数据其实已经写入. Nginx 示例:

完整示例见 `ops/nginx/hr-manager.conf.example`, 关键几项:

```nginx
keepalive_timeout     15s;    # upstream 里, 必须小于 Tomcat 的 20 秒, 否则偶发 502
proxy_connect_timeout 3s;
proxy_send_timeout    300s;   # 大于批量操作的 180 秒
proxy_read_timeout    300s;
client_max_body_size  10m;
```

## 批量操作的约束

批量接口在 `@Transactional(timeout = 180)` 内执行, 事务内不要再调用外部系统 (企微, 对象存储以外的网络调用). 企微推送是异步的, 不占用请求事务.

## 修改时的检查

- 改任何一层, 对照"内层小于外层".
- MySQL 服务端的 `wait_timeout` (默认 8 小时) 要大于连接池的空闲回收时间 (Druid 默认 5 分钟), 现在满足.
- 大表结构迁移 (Flyway) 如果可能超过 30 秒, 迁移前设置 `HRMS_DB_SOCKET_TIMEOUT_MS=0` 运行迁移, 迁移后恢复.
