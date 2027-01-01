# 架构说明

## 分层

| 层 | 位置 | 职责 |
|---|---|---|
| 前端 | `web/src` | React 页面, 表单, 表格, 签名画板 |
| 控制层 | `*/controller` | 参数接收, 权限入口, 返回 `ApiResponse` |
| 服务层 | `*/service` | 业务规则, 事务, 校验, 状态流转 |
| 数据层 | `*/mapper` | MyBatis Plus `BaseMapper` |
| 实体 | `*/entity` | 表映射 |
| 通用 | `common` | 响应, 异常, 菜单, 请求日志 |
| 配置 | `config` | 初始化数据, 分页, BCrypt |

前后端同源部署, 开发时 Vite 把 `/api` 代理到 8080.

接口按访问范围分两层 (ADR-021): `/api/external/**` 外网和内网都可访问 (员工自助), `/api/internal/**` 仅内网访问 (管理端和内部功能); `/api/health` 是存活探针.

## 模块

| 模块 | 说明 |
|---|---|
| auth | 登录, 登出, 会话和权限拦截, 本人资料, 修改密码 |
| user | 用户 CRUD, 个人资料 |
| dept | 部门树, 部门编码 |
| role | 角色, 菜单权限 |
| attendance | 批次, 明细, Excel, 异常, 签名, 提醒 |
| notice | 通知, 模板, 站内消息 |
| integration | 企业微信 client, token 缓存, 异步推送, 发送日志; 对象存储; 导入导出记录 |
| dashboard | 首页聚合统计 |
| common | ApiResponse, 异常, 拦截器, 菜单, 权限注解, 业务开关 |
| config | DataInitializer, `config.seed` 演示数据生成, MyBatis Plus, PasswordEncoder |

依赖方向是单向的, 不允许成环. 右边依赖左边:

```text
common <- role, dept <- user <- auth
common <- user <- integration <- notice <- attendance <- dashboard, config
```

部门删除前要知道部门里有没有人: `dept` 只声明接口 `DepartmentMembers`, 由 `user` 实现. 每个包的职责写在它的 `package-info.java` 里.

## 关键流程

- 登录: 工号 + 密码 -> 校验锁定和密码 -> Session (存数据库, 多实例共享) 只存用户 ID 和会话版本, 身份和权限每个请求重新读取.
- 用户管理: 操作人只能分配和管理权限不超过自己的角色.
- 考勤上传: 解析 Excel -> 校验 -> 按 NEW / OVERWRITE / INCREMENTAL 落库 -> 生成站内消息. "最新批次" 按年月最大实时判断, 不存标记.
- 考勤和处罚清单的列只在 `AttendanceField` / `PenaltyField` 里定义, 导入校验, 模板, 导出和页面列都从这里来.
- 考勤代码按职责分开: `AttendanceImportService` (导入), `AttendanceSignService` (阅读和签字, 状态只在这里流转), `AttendanceNotifier` (消息文案和提醒), `AttendanceBatchService` / `AttendanceRecordService` (查询).
- 考勤状态: UNREAD -> READ -> CONFIRMED. 员工查看变 READ, 勾选同意并签名变 CONFIRMED; 管理员线下签字也变 CONFIRMED.
- 签名: 在线和线下签名都写对象存储, 记录只存键, 查看详情时读取.
- 导入导出: 上传先保存原文件, 再执行导入, 成败都写 `file_transfer_log` (业务事务之外); 导出只记录; 原文件经后端鉴权下载, 下载也记录.
- 通知指定人员: 可按工号或姓名搜索选择, 也可按模板导入工号名单 (只匹配在用员工, 任一匹配不到整批失败), 两者合并去重.
- 通知发布: 按 ALL / DEPT / USER 解析接收人 -> 写通知 -> 每人插入一条 `sys_message`.
- 企微推送: 写站内消息的同一个事务里写一条 `wecom_task` (待发任务); 每个应用实例的定时任务认领并发送 (`FOR UPDATE SKIP LOCKED`, 多实例不重复), 失败按退避重试, 用尽进入 DEAD; 终态结果写 `wecom_message_log`; 企微失败不影响站内消息 (ADR-018).

## 数据库

- 时间一律按北京时间: 应用启动时固定 JVM 时区, 数据库会话时区设为 +08:00, 不依赖服务器或容器的系统设置.

- Flyway 迁移是 schema 唯一来源: `db/migration/mysql`.
- 无物理外键, 由应用层保证一致性.
- 文件内容不入库: 签名和导入原文件在对象存储, 表里只存键. 所有文件经 `FileStore` 写入, 并在 `file_object` 登记大小, 摘要和过期时间 (登记用独立事务, 对象存在则必有登记), 供定时清理使用.
- 站内消息和考勤提醒共用一个 `sys_message` 收件箱, 用类型区分.
- 业务字段和约束见 [DATA-SCOPE.md](DATA-SCOPE.md) 和 [FIELD-CONTRACT.md](FIELD-CONTRACT.md).

## 前端

`web/src` 分三层: `internal/` 管理端页面和 AntD 依赖, `external/` 员工 H5 和无 AntD 的轻量 API 封装, `shared/` 两端共用的纯逻辑和 Axios 基础实例. 没有路由库, 管理端通过 `view` 状态切换页面. 树形菜单由 `/api/external/auth/me` 返回. 交互元素带 `data-testid`.

前端页面 URI 显式指定: 管理端 `/internal/` + `/internal/assets/**`, 员工手机页 `/external/` + `/external/assets/**`; Nginx 不做 SPA 兜底, 其他前端路径返回 404.

## 可观测性

Actuator 暴露 `/actuator/health`, `/actuator/metrics`, `/actuator/prometheus`. 只做技术指标, 业务 service 不注入 metrics. 详见 [MONITORING.md](MONITORING.md).

## 部署

```text
开发: Spring Boot 8080 + 本机 MySQL 8 + 对象存储容器 9000 + Vite 5173 (proxy /api)
生产无容器: MySQL 8 + S3 对象存储 + jar + Nginx; Flyway 启动时执行 db/migration/mysql
生产 Docker: ops/prod/docker-compose.yml (MySQL + silo + backend 镜像 + web/Nginx 镜像)
```

生产建议: Swagger 仅内网访问, 对外网关屏蔽, HTTPS, 会话已存数据库, 不需要粘性会话.

## 非目标

企微 SSO / 通讯录同步 / 电子签名 / 签字回溯, 审批流, OCR, 复杂报表, 多租户. 未实现清单见 [README TODO](../README.md#todo-未实现的需求).
