# 编码约束

只保留不显然、容易踩坑的约束. 通用规范和流程见 `AGENTS.md`.

## 后端

- JDK 8 语法. 禁止 `var`, records, text blocks, `List.of`, `Map.of`, switch expression.
- Controller 只做参数接收和返回, 业务规则放 Service, 数据访问用 Mapper.
- 管理端 admin 接口在 Controller 类或方法标注 `@RequiresPermission`, 权限编码使用 `Menus` 里的常量; 未标注的 `/api/internal/admin/**` 默认拒绝.
- 请求体用 `dto` 里的请求对象接收, 不直接绑定实体, 否则客户端能写 ID, 状态这类字段. 文件下载用 `Downloads` 组装响应.
- 统一 `ApiResponse<T>`, 分页 `PageResult<T>`, 业务错误抛 `BusinessException`.
- 写操作加 `@Transactional`.
- 任何远程调用 (数据库, 对象存储, 企微, 新增的外部依赖) 都必须有显式超时, 不依赖默认值, 并登记到 `docs/TIMEOUTS.md`. 批量事务用 `TransactionTimeouts.BATCH_SECONDS`.
- 项目自定义的环境变量一律加 `HRMS_` 前缀 (如 `HRMS_DB_HOST`), 在 yml 里写成 `${HRMS_XXX:默认值}`, 避免和同一台机器上其他程序的通用变量名 (`DB_HOST`, `LOG_DIR`) 撞车. Spring 自带的 `SPRING_PROFILES_ACTIVE`, `SERVER_ADDRESS` 保持原名. 项目自己的配置项统一放在 `hrms.*` 下 (如 `hrms.storage.bucket`), Spring 宽松绑定映射出的环境变量也是 `HRMS_` 开头, 不会产生通用名字.
- 时间统一 `LocalDateTime`. `created_at` 和 `updated_at` 由 `TimestampMetaObjectHandler` 自动维护, 实体字段加 `@TableField(fill = ...)`, 业务代码不要手写; 用 `lambdaUpdate().set(...)` 这类不带实体的更新不会触发自动填充, 需要自己 set `updated_at`.
- 文本文件换行统一 LF (`.gitattributes` 的 `eol=lf`, `.editorconfig` 的 `end_of_line = lf`); `scripts/git/check-eol.sh` 在 pre-commit, pre-push 和 CI 里检查, 发现 CRLF 会失败. 用脚本或 Python 改文件时不要把换行改掉.
- 不打印密码, token, 密钥.
- 日志用 `@Slf4j` 和占位符 `{}`, 不拼字符串. 写操作的审计由 `RequestLogFilter` 统一记录, 业务代码不要重复记; 只有登录, 锁定这类过滤器看不到结果细节的事件才在 Service 里补一行. 级别: 预期的业务失败 WARN, 系统错误 ERROR 并带异常.
- 日志默认是 JSON (本地可设 `HRMS_LOG_FORMAT=text` 看文本), 不要在消息里自己拼 JSON 或堆栈; 需要查询的信息放进 MDC (如 `trace_id`) 而不是写成特殊格式的文本.
- 把请求里的不可信字符串 (工号, 搜索词等) 放进日志前用 `LogText.safe(...)`, 防止换行伪造日志行和超长内容.
- 固定取值的状态和类型用 Java 枚举 (库里存枚举名), 不要用字符串比较: 字段换成枚举后, `"X".equals(枚举)` 能编译但永远为 false.
- 异步工作不要用进程内线程池 (重启会丢, 多实例各自为政), 统一写任务表并由定时任务认领 (见 ADR-018). 任务里保存提交时的 `trace_id`, 处理时放回 MDC, 日志才能和原请求对上.
- 抛出 `BusinessException` 之前如果已经写库且必须保留 (如登录失败计数), 事务要加 `noRollbackFor = BusinessException.class`, 否则会被回滚. 测试类的 `@Transactional` 会掩盖这个问题, 这类用例不要加事务, 见 `LoginLockoutPersistenceTests`.

## 命名

- 类后缀 `Controller` / `Service` / `Mapper` / `Entity` 用实体名.
- 表名 `sys_xxx` / `xxx_xxx`, 字段小写下划线.

## 数据库

- 主键 `id BIGINT AUTO_INCREMENT`, 时间字段 `created_at`, `updated_at`.
- 逻辑删除用 `status`.
- schema 以 `src/main/resources/db/migration/mysql` 的 Flyway 迁移为唯一来源.
- 变更必须新增迁移, 不修改已应用的迁移.

## 前端

- React 19 函数组件 + hooks, Ant Design 6.
- 统一用 `web/src/internal/api.js` 或 `web/src/external/api.js`, 不在组件里直接写 axios; 公共 axios 基础实例在 `web/src/shared/api.js`. 不要把管理端文案, 常量或 AntD 依赖放进 `shared/` 或 `external/`.
- 新交互元素加 `data-testid`.
- 分页表格用 `hooks/usePagedList`; 编码值的界面文字放 `labels.js`, 用 `CodeTag` 显示; 一个菜单一个页面组件.
- `web/dist` 是构建产物, 不手工编辑, 不提交; 后端 jar 不含页面, 前端单独部署 (ADR-020).

## 企业微信

- 只在 `integration/wecom` 调用企业微信接口; token 内存缓存; secret 用环境变量.
- 企业微信失败不能回滚站内消息; 新增推送场景通过 `WeComTaskService.enqueue` 写任务 (和业务在同一个事务), 不要直接调用企微接口; 发送结果由任务队列写入 `wecom_message_log`.

## DOCX 工具

- 位于 `tools/export-pandoc/`, 不提交原始 docx.
