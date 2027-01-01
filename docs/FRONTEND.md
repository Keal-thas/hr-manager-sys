# 前端设计

## 1. 技术栈

```text
React 19
Vite 8
Ant Design 6
Axios
Vitest (单元测试)
Playwright (E2E)
```

前端源码在 `web/`, 构建产物输出到 `web/dist/`, 该目录被 git 忽略.
前端和后端在同一个仓库, 但分开构建, 分开部署, 后端 jar 不含页面 (ADR-020). 生产由 Nginx 提供静态文件, 见 `ops/nginx`.

## 2. 目录结构

```text
web/
  index.html                     管理端入口
  mobile.html                    员工 H5 入口
  vite.config.js                 构建, 开发代理, Vitest 配置
  playwright.config.js           E2E 配置和 webServer
  src/
    internal/                    管理端专用代码, 仅内网构建
      main.jsx                   React 入口, AntD locale 和 theme
      App.jsx                    会话, 菜单, 视图切换, 初始密码弹窗
      api.js                     AntD message 提示 + shared/api
      theme.js                   AntD 设计 token
      labels.js                  管理端界面文字和常量
      attendanceColumns.js       管理端列查询 hook
      hooks/
        usePagedList.js          分页表格的查询和翻页
      styles.css                 全局设计变量, 布局和响应式
      layouts/
        AppLayout.jsx            侧栏, 顶部栏, 内容区
      components/
        ErrorBoundary.jsx        页面级错误兜底
        CodeTag.jsx              按 labels.js 显示状态标签
      views/
        Login.jsx                登录页
        Dashboard.jsx            首页统计
        MyAttendance.jsx         我的考勤和手写签名
        MyMessages.jsx           站内消息
        Profile.jsx              个人资料和改密
        AdminAttendance.jsx      考勤批次和上传
        attendance/              考勤明细, 异常, 线下签字等弹窗
        AdminNotices.jsx         通知发布
        AdminTemplates.jsx       通知模板
        AdminDepartments.jsx     部门
        AdminRoles.jsx           角色
        AdminUsers.jsx           用户
        AdminTransfers.jsx       导入导出记录
    external/                    员工 H5 专用代码, 可对外构建, 不依赖 AntD
      main.jsx
      MobileApp.jsx
      Entry.jsx
      AttendanceList.jsx
      AttendanceDetail.jsx
      SignPad.jsx
      StatusTag.jsx
      mobile.css
      api.js                     轻量提示 + shared/api
      attendanceColumns.js       手机页列查询 hook
    shared/                      两端共用的纯逻辑和轻量组件, 不依赖 AntD
      api.js                     Axios 基础实例和超时常量
      attendance.js              考勤状态, 时间格式, 列 helper
      SignatureCanvas.jsx       手写签名画布 (Pointer Events + DPR 适配)
  e2e/
    01-auth.spec.js
    02-employee-attendance.spec.js
    03-admin.spec.js
    04-mobile.spec.js       外部员工 H5 手机页
    support/auth.js         登录和菜单辅助
```

## 3. 页面结构

```text
App
  Login                       未登录
  AppLayout                   已登录
    Sider                     品牌区 + 树形菜单
    Header                    页面标题 + 用户信息 + 退出
    Content
      ErrorBoundary
        Dashboard | MyAttendance | MyMessages | Profile
        AdminAttendance | AdminNotices | AdminTemplates | AdminDepartments | AdminRoles | AdminUsers | AdminTransfers
  初始密码 Modal                mustChangePassword 时强制弹出
```

当前没有引入 React Router. 叶子菜单的 code 就是视图 key, 由 `App.jsx` 控制; 一个菜单对应一个页面, 页面内不再用标签页重复菜单.
菜单树由后端 `Menus` 定义, 分组节点只用于展示, 没有可见子菜单时不返回.
这样保持单页演示简单, 后续如果要做深链接, 可以替换为 React Router 而不改页面 API.

### 3.1 考勤与消息页面要点

- 我的考勤: 年/月默认只读, 业务开关 `hrms.feature.attendance-month-selectable` 打开后可选择并查询; 打开签字前标记已阅读; 有处罚时展示处罚明细; 历史列表可打开单月明细.
- 消息通知: 标题检索, 状态筛选, 序号和发布日期, 未读加粗, 详情/阅读入口.
- 考勤管理: 批次支持年/月筛选; 仅最新批次显示提醒; 非最新批次支持线下签字上传; 明细按状态, 部门, 工号或姓名查询.
- 通知管理: 指定员工可手工选择或导入名单, 发布前二次确认; 发布时可选模板; 模板支持标题/状态查询, 停用和恢复.

## 4. 设计系统

`src/internal/theme.js` 定义 Ant Design token:

```text
主色         #1769ff
成功色       #12a150
警告色       #e58a00
错误色       #e5484d
布局背景     #f3f6fb
圆角         10
```

`styles.css` 定义:

```text
--app-brand, --app-ink, --app-muted, --app-surface, --app-bg
登录页居中卡片和渐变背景
侧栏品牌块
统一头部, 内容最大宽度
签名画布
900px 和 560px 两个响应式断点
```

侧栏在 `lg` 以下自动收起, 顶部按钮可以手动展开/收起.

## 5. 状态与错误处理

- 会话状态只在 `App.jsx` 维护, 登录和 `/auth/me` 返回的 `menus` 决定可见菜单.
- 统一请求封装在 `api.js`:
  - `code === 0` 返回 `data`
  - blob 原样返回
  - 401 触发 `app:unauthorized`, App 清空会话
  - 403 显示警告
  - 其他错误显示服务端消息
- `ErrorBoundary` 捕获页面渲染异常, 提供刷新按钮.
- 页面切换时同步 `document.title`.
- 通知发布页读取 `/api/internal/admin/wecom/status`, 显示企业微信是否启用.
- 用户管理页可以编辑企业微信 UserID.

## 6. 测试选择器约定

E2E 优先使用 `data-testid`, 避免依赖 Ant Design 的中文空格和内部 DOM:

```text
login-employee-no
login-password
login-submit
page-title
view-<view>
menu-<view>
dashboard-page
my-attendance-page
attendance-query
attendance-sign-open
attendance-agree
signature-canvas
attendance-sign-submit
my-messages-page
message-keyword
message-status
profile-page
profile-save
admin-attendance-page
attendance-records-open
admin-notices-page
notice-publish-submit
admin-system-page
wecom-status
```

新增交互元素时优先补 `data-testid`, 再写 E2E.
表格内容断言可以用 role 和文本, 但要注意 AntD 会在两个汉字的按钮里插入空格.

## 7. 构建与开发

开发:

```bash
cd web
npm run dev
```

Vite 监听 `5173`, 代理 `/api` 到 `8080`. 开发地址: 管理端 `http://localhost:5173/internal/`, 员工手机页 `http://localhost:5173/external/`.

构建:

```bash
cd web
npm test
npm run build
```

构建产物:

```text
web/dist/internal/index.html   管理端, 资源在 /internal/assets/**
web/dist/external/mobile.html  员工手机页, 资源在 /external/assets/**
```

不要手工编辑该目录, 不要提交到 git. 本地想让后端 8080 同时提供页面: `HRMS_WEB_DIR=file:/绝对路径/web/dist/` (末尾要有斜杠).

接口调用的超时见 [TIMEOUTS.md](TIMEOUTS.md): 普通请求 30 秒, 批量请求用 `BATCH_TIMEOUT` (180 秒).

依赖拆分:

```text
react   React 运行时
antd    Ant Design 和图标
axios   HTTP 客户端
```

## 8. E2E

```bash
cd web
npm run e2e
```

使用 Playwright 自带的 Chromium.
E2E 只跑 Chromium, 这是有意选择, 不维护跨浏览器矩阵.
首次运行前下载浏览器:

```bash
cd web
npx playwright install chromium
```

或者一键安装并运行:

```bash
E2E_INSTALL_BROWSER=1 bash scripts/test/agent-check.sh full
```

E2E 使用 `application-e2e.yml`:

```text
本机 MySQL 8 的 hr_e2e 库
端口 18080
每次启动重置 hr_e2e 并写入种子数据
```

覆盖:

- 未登录访问, 错误密码, 管理员菜单, 退出后 401
- 员工阅读考勤, 勾选同意, canvas 签名, 确认成功
- 消息列表, 全部已读, 个人资料保存
- 管理员用户/部门浏览, 发布通知, 下载模板, 查看明细
- Actuator health 和 prometheus

报告:

```text
web/playwright-report/index.html
web/test-results/
```

两者都已加入 `.gitignore`.


## 9. 企业微信 H5

员工自助 H5 已实现, 入口是 `web/mobile.html` 和 `/external/`:

```text
web/src/external/    H5 页面, 不依赖 AntD
web/src/internal/    PC 管理端
web/src/shared/      两端共用的纯逻辑和 Axios 基础实例
```

当前 H5 页面包括: 考勤列表, 考勤明细, 手写签字. 消息通知, 个人资料, 修改密码等扩展页面仍待做.

布局原则:

```text
手机企业微信    底部 Tab, 卡片, 全屏签名
PC 企业微信     最大宽度 720-900, 居中, 卡片
管理后台        保持现有侧栏和宽表
```

断点:

```text
< 600px
600-900px
> 900px
```

考勤明细按组展示:

```text
基础信息
出勤汇总
请假和异常
加班和调休
签字确认
```

E2E 规划:

```text
390x844 手机视口
800x900 企业微信 PC 窄窗口
```

只覆盖 Chromium, 不扩跨浏览器矩阵.

## 手机页 (企业微信 H5)

页面 URI 是显式指定的: 管理端 `/internal/` 对应 `web/dist/internal/index.html`, 员工手机页 `/external/` 对应 `web/dist/external/mobile.html`. 两次构建分别输出静态资源到 `/internal/assets/**` 和 `/external/assets/**`, 对外网关只暴露 `/external/` 和 `/external/assets/**`. Nginx 不做 SPA 兜底, 其他前端路径返回 404.

`web/mobile.html` 是第二个页面入口, 代码在 `web/src/external/`, 给员工在企业微信里看考勤和签字用. 它不依赖 Ant Design, 只使用 `shared/` 里的纯逻辑, 共享签名组件和自己的轻量 API 封装; 管理端代码在 `web/src/internal/`.

打开流程 (`Entry.jsx`): 已有会话直接进; 带着企微的 `code` 跳回来就 `POST /api/external/auth/wecom-login`; 都没有就取 `GET /api/external/auth/wecom-entry` 的授权地址跳转. 默认企业微信登录失败直接失败; 后端开关 `HRMS_WECOM_EXTERNAL_PASSWORD_LOGIN_ENABLED` 打开时, 前端通过 `GET /api/external/auth/login-options` 得知后显示工号密码登录, 调用 `POST /api/external/auth/password-login`. 登录细节见 [WECOM.md](WECOM.md).
