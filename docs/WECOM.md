# 企业微信集成

## 1. 范围

当前只做企业微信应用消息推送:

```text
考勤通知
考勤提醒
考勤异常提醒
通知发布
```

员工自助 (企微身份自动登录, 查看考勤, 手写签字) 使用 H5 手机页 `web/mobile.html`:

- 企微网页授权跳转带回 `code`, 后端通过 `POST /api/external/auth/wecom-login` (oauth=true) 用 `cgi-bin/auth/getuserinfo` 换成员 UserID.
- 技术栈和管理端一致, 本机浏览器就能预览. 配置要求: 应用的可信域名设为前端域名, 授权跳转地址是 `https://<域名>/external/`.
- 原 `miniapp/` 小程序原型已删除, 员工端统一使用 H5.

外网工号密码登录开关:

- 默认关闭: 企业微信登录失败或未启用时直接失败, H5 不显示密码登录表单.
- 打开方式: 统一业务开关 `hrms.feature.external-password-login-enabled=true` 或环境变量 `HRMS_WECOM_EXTERNAL_PASSWORD_LOGIN_ENABLED=true`, 重启后端生效.
- 打开后: H5 通过 `GET /api/external/auth/login-options` 读到开关, 显示工号密码登录并调用 `POST /api/external/auth/password-login`; 该接口使用和管理端登录相同的 5 次错误锁定 15 分钟策略.
- 仅用于测试或突发应急, 用完关闭; 本机 `ops/local/docker-compose.yml` 已默认打开.

UserID 到员工的映射见第 4 节; 登录不校验密码.

需求说明书要求企微工作台员工自助、企微身份登录和企微侧电子签名, 当前未实现:

```text
企微工作台入口配置 (把手机页挂到工作台)
H5 消息通知、个人中心和修改密码页面
企微侧电子签名和签字过程回溯
```

管理员线下签字上传已实现, 和在线签名一样存对象存储, 不等同于企微侧电子签名.

缺口清单见 [README TODO](../README.md#todo-未实现的需求).

非目标:

```text
企业微信通讯录同步
审批流
```

站内消息仍然保留. 企业微信是第二个通知通道, 不是替代.

## 2. 流程

```text
业务动作
  -> MessageService.send
     -> 写入 sys_message
     -> WeComTaskService.enqueue: 同一个事务里写入 wecom_task (PENDING)

每个应用实例的定时任务 WeComTaskWorker (默认每 2 秒)
  -> WeComTaskService.claim: FOR UPDATE SKIP LOCKED 认领一批, 标记 SENDING 并设租约
  -> WeComNotifier.deliver (事务之外)
     -> 查 sys_user.wecom_user_id
     -> WeComClient
        -> 获取并缓存 access_token
        -> POST /cgi-bin/message/send
  -> WeComTaskService.complete
     -> 成功: SENT; 无账号: SKIPPED; 都写入 wecom_message_log
     -> 失败: 退避后重试; 次数用尽或错误不可重试: DEAD, 写入 wecom_message_log (FAILED)
```

关键点:

- 站内消息同步落库, 不依赖企业微信; 任务和站内消息在同一个事务里, 业务回滚则任务也不存在
- 多个应用实例同时运行, 任务靠数据库行锁认领, 不会重复发送; 实例越多处理越快
- 实例崩溃: 任务停在 SENDING, 租约 (默认 5 分钟) 到期后自动回到待发, 由别的实例重新发送. 这时可能出现极少量重复推送 (崩溃时正在发送的那一条), 企微接口本身没有幂等键, 属于可接受范围
- 企业微信失败不回滚业务事务
- 发送日志只记最终结果, 中间的重试看 `wecom_task.attempts` 和 `last_error`
- 提交任务时的 trace_id 保存在任务里, 发送的日志沿用它, 能和发布通知的那次请求对上
- 限速: 每次最多认领 `batch-size` 条, 顺序发送; 想降低对企微的调用频率就调小批量或加大间隔

## 3. 配置

`application.yml`:

```yaml
hrms:
  feature:
    wecom-enabled: ${HRMS_WECOM_ENABLED:false}
    external-password-login-enabled: ${HRMS_WECOM_EXTERNAL_PASSWORD_LOGIN_ENABLED:false}
  wecom:
    corp-id: ${HRMS_WECOM_CORP_ID:}
    agent-id: ${HRMS_WECOM_AGENT_ID:}
    secret: ${HRMS_WECOM_SECRET:}
    base-url: https://qyapi.weixin.qq.com
    connect-timeout-ms: 3000
    read-timeout-ms: 5000
    use-employee-no-fallback: true
    max-content-length: 2000
```

业务行为开关统一在 `hrms.feature` 下, 企业微信连接参数在 `hrms.wecom` 下.

生产环境使用环境变量:

```bash
export HRMS_WECOM_ENABLED=true
export HRMS_WECOM_CORP_ID=...
export HRMS_WECOM_AGENT_ID=...
export HRMS_WECOM_SECRET=...
```

不要把 corpId, agentId, secret 写进仓库.

默认关闭. 关闭时:

- 只发送站内消息
- 不创建企业微信异步任务
- 不写企业微信发送日志

## 4. 用户映射

`sys_user` 新增 `wecom_user_id`.

解析顺序:

```text
1. sys_user.wecom_user_id
2. 如果 use-employee-no-fallback=true, 使用 employee_no
3. 都没有, 记录 SKIPPED, 不发送
```

管理页面:

```text
系统管理 -> 用户管理 -> 企业微信 UserID
```

留空表示跟随工号.

## 5. 消息格式

企业微信应用消息使用 `text` 类型:

```json
{
  "touser": "wecom-user-id",
  "msgtype": "text",
  "agentid": 1000002,
  "text": {
    "content": "标题\n内容"
  },
  "safe": 0
}
```

内容会按 `max-content-length` 截断.

## 6. Token 和重试

- `gettoken` 获取 `access_token`
- 内存缓存, 提前 120 秒过期
- `errcode` 为 40014, 42001, 41001 时认为 token 失效
- 清空缓存, 重新获取 token, 重试一次
- 其他错误直接失败并记录日志

## 7. 异步和降级

使用数据库任务表 `wecom_task`, 不使用进程内线程池 (ADR-018):

- `MessageService.send` 在同一个事务里写 `sys_message` 和 `wecom_task`; 业务回滚时任务也不存在
- 每个应用实例的 `WeComTaskWorker` 定时认领任务并顺序发送, 多实例用 `FOR UPDATE SKIP LOCKED` 不重复处理
- 发送失败按退避重试, 用尽或永久错误进入 DEAD; 最终结果写 `wecom_message_log`
- 企业微信不可用时只影响推送, 不影响站内消息
- 吞吐上限取决于 `batch-size` 和 `poll-interval-ms`; 当前是每人一次调用, 没有合并接收人

生产建议:

- 同一条通知发给很多人时, 企微的发送接口支持一次传入多个接收人, 可以合并请求, 大幅减少调用次数 (现在是每人一次, 5000 人约 5000 次调用)
- 监控 `wecom_task` 的 DEAD 数量和 `wecom_message_log` 的失败率; 管理端 `GET /api/internal/admin/wecom/status` 返回待发和死信条数
- 排除故障 (如企微配置, 网络) 后, 用 `POST /api/internal/admin/wecom/tasks/retry-dead` 把死信放回队列重发

## 7.1 推送任务表和参数

`wecom_task`: id, user_id, scene, title, content, trace_id, status (PENDING / SENDING / SENT / SKIPPED / DEAD), attempts, next_attempt_at, locked_until, last_error, created_at, updated_at.

`hrms.wecom.task` (见 `application.yml`):

| 配置 | 默认 | 说明 |
|---|---|---|
| `poll-interval-ms` | 2000 | 定时任务间隔 |
| `batch-size` | 50 | 每次认领条数, 同时限制发送速度 |
| `max-attempts` | 4 | 最多尝试次数, 用尽进入 DEAD |
| `retry-delays-seconds` | 10,60,300 | 第 1, 2, 3 次失败后等多久再试, 之后沿用最后一个 |
| `lease-seconds` | 300 | 认领后的租约, 要大于一批的最长处理时间 |
| `finished-retention-days` | 7 | 成功和跳过的任务保留天数, 每天 03:30 分批清理 |
| `dead-retention-days` | 90 | 死信保留天数 |

不重试的企微错误: 60111 (UserID 不存在), 81013 (UserID 全部非法), 直接进入 DEAD.

## 8. 发送日志

表:

```text
wecom_message_log
  user_id
  employee_no
  wecom_user_id
  scene
  title
  content
  status       SENT / FAILED / SKIPPED
  errcode
  errmsg
  created_at
```

查询接口:

```text
GET /api/internal/admin/wecom/logs?page=1&size=10
```

## 9. 管理接口

```text
GET /api/internal/admin/wecom/status
GET /api/internal/admin/wecom/logs?page=1&size=10
```

`status` 返回:

```json
{
  "enabled": true,
  "configured": true,
  "ready": true,
  "agentId": "1000002",
  "useEmployeeNoFallback": true
}
```

不返回 secret 和 corpId 明文.

权限:

```text
/api/internal/admin/wecom/**  -> admin-notice
```

管理员和 HR 可以查看, 普通员工 403.

## 10. 前端

通知发布页面顶部显示企业微信状态:

```text
企业微信推送已启用
企业微信推送未启用, 当前仅发送站内消息
企业微信已开启但配置不完整
```

用户管理页面可以编辑企业微信 UserID.

## 11. 测试

```text
WeComClientTest
  token 获取和缓存
  发送文本
  token 失效重试一次

WeComNotifierTest
  发送成功日志
  无映射 SKIPPED
  发送失败 FAILED
  未启用不产生任务

AuthorizationApiTests
  员工不能访问 WeCom 管理接口
  HR 和管理员可以访问

后端集成测试在 MySQL 上校验 Flyway 创建 wecom_user_id, wecom_message_log 和 wecom_task, 并验证任务队列的认领, 重试, 死信和租约恢复 (`WeComTaskServiceTests`).
```

本地默认 `hrms.feature.wecom-enabled=false`, 不会请求真实企业微信.

## 12. 生产检查

- 企业微信应用已创建并获取 corpId, agentId, secret
- 应用可见范围包含所有需要通知的员工
- 用户 `wecom_user_id` 已维护, 或者确认工号就是 WeCom UserID
- 企业微信可信 IP 已配置
- 通过 HTTPS 访问企业微信接口
- secret 只放在环境变量或密钥管理系统
- 观察 `wecom_message_log` 的 FAILED 比例
- 大批量通知走队列或批量接口


## 13. 企业微信 H5 与内嵌视图

员工 H5 已实现考勤列表, 考勤明细和手写签字; 企微工作台入口, H5 消息/个人中心/修改密码页面和企微 PC 管理页仍未做.

如果后续要做, 不要把 PC 管理后台原样搬进去.

### 13.1 两个使用场景

```text
企业微信 PC 端    横向, 窗口宽, 可能是窄侧栏或独立窗口
企业微信手机端    竖向, 窄屏, 有安全区和键盘遮挡
```

不能假设:

- PC 企业微信一定有 1440px 宽度
- 手机端可以放下 30 多列的考勤表
- 鼠标 hover 在手机上可用

### 13.2 一个代码库, 两个 Shell

当前结构:

```text
web/src/
  internal/
    App.jsx               现有 PC 管理端
    layouts/AppLayout.jsx PC 侧栏布局
    components/           管理端组件
    api.js                AntD 提示 + shared/api
    theme.js              AntD 主题
  external/
    Entry.jsx             员工 H5 登录
    MobileApp.jsx         员工 H5 外壳
    AttendanceList.jsx
    AttendanceDetail.jsx
    SignPad.jsx
    api.js                轻量提示 + shared/api, 不依赖 AntD
  shared/
    api.js                Axios 基础实例和超时常量
    attendance.js         考勤状态, 时间格式和列 helper
    SignatureCanvas.jsx   手写签名画布
```

共享:

- Axios 基础实例和超时常量
- 考勤状态, 时间格式和列 helper
- 手写签名画布 (Pointer Events + DPR 适配)

分开:

- 管理端和 H5 的页面, 布局, 样式
- 管理端使用 AntD, H5 使用轻量组件和自己的提示
- 管理端的内部文案和常量不进入 H5 构建
- 移动端安全区处理

### 13.3 手机端布局

```text
底部 Tab 导航
卡片列表
全屏签名
底部固定确认按钮
```

考勤明细分组显示:

```text
基础信息
出勤汇总
请假和异常
加班和调休
签字确认
```

不要渲染 34 列宽表. 宽表只保留在 PC 管理端.

### 13.4 PC 企业微信布局

```text
最大宽度 720-900
居中
卡片布局
不使用左侧管理菜单
```

即使横向, 也用员工视图, 不是管理员视图.

### 13.5 响应式断点

```text
< 600px     手机卡片
600-900px   平板或 PC 窄窗口
> 900px     可以两列卡片
```

现有 900px 和 560px 断点可以复用, 但企业微信 H5 需要独立 Shell.

### 13.6 OAuth 登录

企业微信 H5 已支持网页授权免密登录, 流程:

```text
企业微信打开 H5
  -> GET /api/external/auth/wecom-entry 获取授权地址
  -> 跳转企业微信 OAuth
  -> 回调携带 code
  -> POST /api/external/auth/wecom-login (oauth=true)
  -> 后端用 code 换 userid
  -> 查 sys_user.wecom_user_id (或工号回退)
  -> 建立会话
```

注意:

- code 只能用一次
- OAuth state 参数校验尚未实现
- 换到的 userid 必须能在 sys_user 中匹配
- 匹配不到要给出明确错误
- 不要把 corp secret 下发到前端

### 13.7 测试规划

Playwright 增加两个视口:

```text
mobile 390x844
desktop wecom 800x900
```

断言:

- 没有横向滚动
- 底部 Tab 可见
- 考勤卡片可读
- 签名画布全屏
- 按钮不被安全区遮挡

不做跨浏览器矩阵, 只覆盖 Chromium 的两个视口.

### 13.8 分阶段

```text
阶段 1  已完成  企业微信应用消息
阶段 2  部分完成  企业微信 H5, OAuth, 我的考勤, 手写签字; 消息, 个人中心, 修改密码待做
阶段 3  未实现  企微侧电子签名 (JS-SDK 图片), 签字过程回溯
```

电子签名是独立能力, 不和消息推送绑在一起.

## 14. 当前结论

```text
企业微信先当通知通道
员工 H5 已承载考勤确认, 扩展页面按需补齐
横屏和竖屏用响应式加独立 Shell, 不是复制两套系统
管理后台保持 PC 不变
```

## 15. 本地联调和测试环境

- 企业微信没有独立的 API 沙箱. 自建应用联调通常注册一个免费测试企业, 创建自建应用, 把测试成员加入可见范围; 服务商后台的 `测试企业` 面向第三方/代开发应用, 自建应用不需要走那里.
- 需要准备: `CorpID` (我的企业 -> 企业信息), `AgentID` 和 `Secret` (自建应用详情), 成员 `UserID` (通讯录成员详情). 在本系统用户管理里把 `企业微信 UserID` 填成成员 UserID, 或者让成员 UserID 与工号一致.
- 工作台应用主页: 应用详情 -> 工作台应用主页 -> 网页, 填 `https://<域名>/external/`.
- OAuth 回调域名: 应用详情 -> 网页授权及JS-SDK -> 可信域名. 只填域名, 不带协议和路径, 必须与 `redirect_uri` 的域名完全一致; 域名归属校验文件要放在域名根目录. 是否允许备案信息以管理后台提示为准.
- 企业可信 IP: 应用详情 -> 开发者接口 -> 企业可信IP, 填后端出口公网 IP. 未配置时 `gettoken` 可能成功, 但发消息、读取应用或 `getuserinfo` 会返回 `60020` (`not allow to access from your ip`).
- 本地用 Tailscale Funnel 暴露 Vite 时代只需要暴露 `5173`: `/external/` 和 `/api` 都由 Vite 提供, `/api` 由 Vite 代理到后端 `8080`. Vite 默认会拦截未知 Host, 需要在本地临时允许该域名, 不要把机器名写进仓库.
- 企业微信内置 WebView 可能不执行 Vite 开发模式的 ES Module/现代 JS, 表现是白屏. 排查时可以先放一个纯传统脚本的最小 HTML 页面, 并监听 `window.onerror` 和渲染超时; 正式的企业微信 H5 应使用传统脚本或兼容性好的构建产物, 不要依赖 ES Module 和后台 JS API. 当前仓库的手机页仍是 Vite/React 版本, 继续使用 H5 前需要处理这个兼容问题.
- 本地凭证放 `ops/storage/.env` (已被 `.gitignore` 忽略, Spring 通过 `spring.config.import` 自动加载) 或环境变量; 不要把 `CorpID`、`AgentID`、`Secret`、S3 key 等写入代码、文档、提交历史或聊天记录.
