# 人事综合管理系统

[![CI](https://github.com/Keal-thas/hr-manager-sys/actions/workflows/ci.yml/badge.svg)](https://github.com/Keal-thas/hr-manager-sys/actions/workflows/ci.yml)

一个简化的 HR 管理系统, 覆盖考勤确认, 消息通知, 部门/角色/用户管理和权限菜单.

需求来源是一份较粗的需求文档, 本项目按"能开发, 能演示, 保持简单"的原则做了取舍. 需求范围包含人事综合管理系统 PC 端和"企微同步实行"两部分; 本期接入企业微信应用消息推送, 员工自助 H5 已支持企微网页授权登录和我的考勤签字; 企微工作台入口、H5 消息/个人中心、企微侧电子签名和签字回溯仍未实现, 清单见 [TODO: 未实现的需求](#todo-未实现的需求).

## 技术栈

- JDK 8
- Spring Boot 2.7.18
- MyBatis Plus 3.5.18.1
- Druid 1.2.28 (连接池)
- MySQL 8 (所有环境)
- S3 协议对象存储 (本地用 pgsty/silo), AWS SDK for Java 2
- React 19 + Vite 8 + Ant Design 6
- Vitest (前端单元测试)
- Playwright (浏览器 E2E)
- Flyway (数据库版本管理)
- 企业微信应用消息 (可选, 默认关闭)
- Spring Boot Actuator + Micrometer + Prometheus
- Prometheus + Grafana (可选监控栈)
- Apache POI (Excel 导入导出)
- BCrypt 密码加密

## 功能

- 登录: 工号 + 密码, 连续 5 次错误锁定 15 分钟, 初始密码强制修改
- 我的考勤: 查看最新考勤, 阅读即已读, 手写签名确认, 历史考勤
- 消息通知: 站内消息, 未读状态, 全部已读
- 个人中心: 联系方式修改, 密码修改
- 考勤管理: 月度考勤 Excel 上传 (新增/覆盖/增量), 明细查看, 提醒, 异常清单上传, 导出
- 通知管理: 全员/部门/指定员工发布 (支持导入名单), 通知模板
- 导入导出记录: 谁在什么时候导入导出了什么, 保存导入原文件, 可回下载
- 系统管理: 部门树, 角色权限, 用户管理, 重置密码, 启停用
- 企业微信: 站内消息同步落库, 应用消息异步推送, 发送日志, 用户 UserID 映射
- 可观测性: 健康检查, HTTP/JVM/进程/连接池技术指标, Prometheus 抓取, Grafana 面板
- 质量保障: 后端集成测试, 前端单元测试, Playwright E2E, CI 三档校验

## 快速启动

本地开发有两种方式, 都是 `local` profile:

### 方式一: 有 Docker

只需要 Docker, 执行:

```bash
docker compose -f ops/local/docker-compose.yml up -d
docker compose -f ops/local/docker-compose.yml logs -f backend
```

启动 MySQL, silo, backend, Vite 四个容器, 访问 `http://localhost:5173/internal/` 和 `http://localhost:5173/external/`. 详见 [docs/LOCAL-DOCKER.md](docs/LOCAL-DOCKER.md).

### 方式二: 无 Docker

应用, 数据库和前端直接跑在宿主机, 需要 JDK 8, Maven 3.9+, Node 20+, MySQL 8 和 S3 协议对象存储. 详见 [docs/LOCAL-NATIVE.md](docs/LOCAL-NATIVE.md).

依赖本机 MySQL 8. 默认连接 `localhost:3306`, 用户 `root`, 密码为空; 可通过 `HRMS_DB_HOST` / `HRMS_DB_PORT` / `HRMS_DB_NAME` / `HRMS_DB_USERNAME` / `HRMS_DB_PASSWORD` 覆盖. 开发库名 `hr_dev` 会在首次启动时自动创建.

如果使用仓库自带的本地 silo, 首次执行会生成密钥文件 `ops/storage/.env` (应用和容器共用, 不入库); 这一步需要 Docker:

```bash
bash scripts/ops/storage.sh
```

已有外部 S3 时直接通过 `HRMS_S3_*` 环境变量传入, 不需要启动 silo 容器.

启动后端 (必须指定 Spring profile, 本地开发用 `local`):

```bash
mvn clean -DskipTests package
java -jar target/hr-manager-sys-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

另开终端启动前端:

```bash
cd web
npm ci
npm run dev
```

访问:

```text
http://localhost:5173/internal/
http://localhost:5173/external/
```

后端接口在 `http://localhost:8080`; 后端 jar 只提供接口, 不包含页面. 前端单独构建的产物在 `web/dist`, 不提交到 git, 部署方式见 [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).

接口文档:

```text
http://localhost:8080/swagger-ui.html
http://localhost:8080/v3/api-docs
```

文档为 OpenAPI 3, 由 springdoc 根据代码生成, YAML 版本在 `/v3/api-docs.yaml`. 所有环境都开启, 生产仅内网使用; 对外网关应屏蔽 `/swagger-ui*` 和 `/v3/api-docs*`.

在 Swagger UI 里先调用登录接口, 之后浏览器自动携带会话 Cookie. 新增接口时补 `@Operation` 说明, 出入参用类型化的类, 字段加 `@Schema`.

监控:

```text
http://localhost:8080/actuator/health
http://localhost:8080/actuator/metrics
http://localhost:8080/actuator/prometheus
```

本地 Prometheus + Grafana:

```bash
bash scripts/ops/monitoring.sh
```

Grafana: `http://127.0.0.1:3000` (密码见 `ops/monitoring/.env`), Prometheus: `http://127.0.0.1:9090`. 指标存 Prometheus 硬盘, 默认保留 90 天; 全部自建, 不依赖云服务.

首次启动会自动建表并写入演示数据 (Flyway 迁移 + `DataInitializer`).

## 默认账号

| 角色 | 工号 | 密码 |
|---|---|---|
| 系统管理员 | 10001 | Admin1234 |
| 人事专员 | 10002 | Hr123456 |
| 普通员工 | 10003 | Emp123456 |
| 普通员工 | 10004 | Emp123456 |

## 配置 profile

| profile | 配置文件 | 用途 |
|---|---|---|
| `local` | `src/main/resources/application-local.yml` | 本地开发, 必须显式指定 `SPRING_PROFILES_ACTIVE=local` |
| `prod` | `src/main/resources/application-prod.yml` | 生产部署, 关闭种子数据, 使用 `hr_manager` 库; 接口文档仅内网访问 |
| `e2e` | `src/main/resources/application-e2e.yml` | E2E 测试, `hr_e2e` 库, `hr-e2e` 桶, 打开 H5 密码登录开关; 端口 18080 由启动脚本/compose 传入 |
| `test` | `src/test/resources/application-test.yml` | 后端单元/接口测试, 临时库 `hr_test_<random>` |

公共配置在 `application.yml`; 所有环境启动都必须显式指定 profile, 不存在默认 profile. 本地 Docker 开发环境由 `ops/local/docker-compose.yml` 显式设置 `SPRING_PROFILES_ACTIVE=local`.

业务功能开关统一放在 `hrms.feature`:

| 配置 | 环境变量 | 默认 | 用途 |
|---|---|---|---|
| `hrms.feature.wecom-enabled` | `HRMS_WECOM_ENABLED` | `false` | 企业微信应用消息推送 |
| `hrms.feature.external-password-login-enabled` | `HRMS_WECOM_EXTERNAL_PASSWORD_LOGIN_ENABLED` | `false` | 外网 H5 工号密码登录 |
| `hrms.feature.attendance-month-selectable` | `HRMS_ATTENDANCE_MONTH_SELECTABLE` | `false` | 员工端我的考勤选择年月查询 |

## 前端开发

前端源码在 `web/`, 构建产物输出到 `web/dist/`, 已被 git 忽略. 前端和后端在同一个仓库, 但分开构建, 分开部署 (ADR-020).

```bash
cd web
npm install
npm run dev
```

开发地址: 管理端 `http://localhost:5173/internal/`, 员工手机页 `http://localhost:5173/external/`; Vite 会代理 `/api` 到 `8080`.

端口约定:

- 开发: 页面访问 5173 (改代码即时生效), 8080 只提供接口和接口文档.
- 部署: Nginx 提供 `web/dist` 里的静态文件, 并把 `/api` 转发给应用 (示例 `ops/nginx/hr-manager.conf.example`). 后端 jar 不含页面.
- 只想用一个端口 (沙箱, E2E, 临时演示): 先 `cd web && npm run build`, 再用 `HRMS_WEB_DIR=file:$(pwd)/web/dist/` 启动后端, 8080 同时提供页面和接口.

修改前端后重新构建:

```bash
cd web
npm test
npm run build
```

浏览器 E2E:

```bash
cd web
npm run e2e
```

使用 Playwright 自带的 Chromium, 首次运行前执行 `npx playwright install chromium`.

## 部署

生产支持两种部署方式, 详见 [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md):

- Docker 部署: `ops/prod/docker-compose.yml`, 构建 `ops/prod/backend.Dockerfile` 和 `ops/prod/web.Dockerfile` 两个镜像, 启动 MySQL, silo, backend, Nginx(web). 单机参考命令:

```bash
cp ops/prod/.env.example ops/prod/.env
# 修改 ops/prod/.env 里的密码和密钥
docker compose -f ops/prod/docker-compose.yml up -d --build
```

- 无容器部署: jar + 宿主机 Nginx + 独立 MySQL / 对象存储.

无容器部署步骤:

1. 创建数据库 `hr_manager`
2. 设置 `HRMS_DB_HOST` / `HRMS_DB_PORT` / `HRMS_DB_NAME` / `HRMS_DB_USERNAME` / `HRMS_DB_PASSWORD` 环境变量, 以及对象存储的 `HRMS_S3_ENDPOINT` / `HRMS_S3_ACCESS_KEY` / `HRMS_S3_SECRET_KEY`
3. 打包后端 (jar 只含接口) 和构建前端 (`web/dist`):

```bash
mvn clean -DskipTests package
cd web && npm ci && npm run build && cd ..
```

4. 启动:

```bash
java -jar target/hr-manager-sys-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

`prod` 下监控端点与业务共用端口 `8080`, 需在反向代理或防火墙屏蔽 `/actuator/**`, 见 [docs/MONITORING.md](docs/MONITORING.md).

Flyway 会在启动时自动执行 `db/migration/mysql` 下的迁移, 不再手工执行 schema 文件.

企业微信推送通过 `WECOM_*` 环境变量配置, 默认关闭. 详见 [docs/WECOM.md](docs/WECOM.md).

基础种子数据 (账号, 部门和少量业务数据) 在空库启动时写入. 需要大批量模拟数据时开启 `hrms.seed.demo`, 用 Datafaker 追加约 20000 名员工 (工号 20001 到 40000, 密码同普通员工演示账号), 近 24 个月考勤, 多层部门, 处罚, 通知和模板, 只生成一次, 已有数据保留. 已有开发库如果之前按较小规模生成过, 不会自动补齐新增员工或月份, 需要重新生成时先执行 `docker compose -f ops/local/docker-compose.yml down` 并删除 `hr-local_mysql-data` 和 `hr-local_storage-data` 数据卷 (见 [docs/LOCAL-DOCKER.md](docs/LOCAL-DOCKER.md)). 可用 `HRMS_SEED_DEMO_EMPLOYEES` 和 `HRMS_SEED_DEMO_MONTHS` 调整员工数和月份数:

```bash
mvn clean -DskipTests package
HRMS_SEED_DEMO=true java -jar target/hr-manager-sys-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

`prod` profile 默认关闭演示数据:

```yaml
hrms:
  seed:
    enabled: false
```

首次部署用 SQL 创建第一个管理员账号, 后续用户通过系统管理页面创建.

## 文件存储

导入的原文件和签名图片存 S3 协议对象存储. 每个文件在表 `file_object` 登记大小, 摘要和过期时间, 每天定时删除已到期的文件 (登记记录保留); 默认不过期, 可用 `hrms.storage.retention-days.<类别>` 设置保留天数 (类别: `signature`, `attendance`, `penalty`, `offline_signature`, `notice_recipient`), 只影响新文件. 配置项: `HRMS_S3_ENDPOINT` (默认 `http://127.0.0.1:9000`), `HRMS_S3_ACCESS_KEY`, `HRMS_S3_SECRET_KEY`, 可选 `HRMS_S3_REGION`, `HRMS_S3_BUCKET` (默认 `us-east-1`, `hr-files`). 缺少密钥时应用拒绝启动, 桶不存在时自动创建.

本地对象存储用 pgsty/silo (社区维护的 MinIO 分支), 启动方式见快速启动, 管理页面 http://127.0.0.1:9001. 开发, 测试, E2E 和 CI 走同一套 S3 实现, 只是桶不同 (`hr-files`, `hr-test`, `hr-e2e`). 生产环境需备份存储数据, 且只在内网开放.

## 设计取舍

- 企业微信做应用消息推送, 站内消息和 WeCom 同时发送; 员工 H5 支持企微网页授权登录和考勤签字. 企微工作台入口、H5 消息/个人中心、企微侧电子签名和签字回溯未实现, 见 TODO.
- 部门最多 5 级. 原因是部门编码 10 位, 每级 2 位; 原需求里"6 级"和 10 位编码矛盾, 这里按 5 级实现.
- 考勤数据当前实现把 Excel 中识别到的非空字段原样存入 `data_json`; 空单元格和未识别列不落库. 关键字段单独建列用于查询和状态流转. 是否拆列或建子表尚未决策.
- 导入原文件和签名图片存 S3 对象存储, 数据库只存键.
- 站内消息在请求内同步写入 (本机实测 5000 人约 1 秒); 企微推送走数据库任务表异步发送.
- 不处理 OCR, 文档截图, 外部附件.
- 密码规则: 8-50 位, 必须包含大写/小写/数字, 不含汉字和空格.

## TODO: 未实现的需求

需求说明书的支持范围是"人事综合管理系统 PC 端及企微同步实行". 当前已完成企业微信应用消息推送和员工 H5 考勤确认, 以下需求项未实现:

- [ ] 企微工作台 "员工自助" 入口: "我的考勤" 和 "消息通知" 入口, 未读数角标, 点击跳转对应页面. 需求 2.2.1.2.
- [ ] 企微身份登录: 需求是自动带出工号, 用户只输入密码. 当前 H5 走企微网页授权免密登录, 是否仍要输入密码待业务确认. 需求 2.2.1.3.3 第 5 条.
- [ ] 企微 H5 消息通知、个人中心和修改密码页面: 我的考勤和手写签字已完成, 其余页面仍待做, 并需适配手机企微和 PC 企微. 需求 2.2.1.3, 2.2.1.4.
- [ ] 签字过程回溯: 点击签名后记录整个签字过程, 支持回放和审计. 需求 2.2.1.3.3 第 22 条.
- [ ] 管理员查看企微电子签名: 考勤明细点击 "员工本人签字确认" 显示企微侧签名图片. 当前只能查看本系统 canvas 签名. 需求 2.1 考勤管理.
- [ ] 企微消息文案和跳转对齐需求: 按需求文案区分考勤生成、考勤调整和考勤异常, 并支持从企微消息跳回对应页面. 需求 2.2.1.1.3.
- [ ] 通知内容富文本编辑: 加粗, 字体, 对齐, 插入表格, 预览等. 当前是纯文本. 需求 2.1.5.2.1 第 9 条.
- [ ] 并发和长时间压测: 需求 3.1, 3.2 的 100 人并发未验证. 单次批量操作已手工实测 (本机, 企微关闭): 5000 条考勤导入约 3 秒, 5000 人通知约 1 秒, 远低于 180 秒要求.

## 目录结构

```text
src/main/java/com/hrmanager
  auth        登录, 密码
  user        用户
  dept        部门
  role        角色
  attendance  考勤批次, 明细, Excel, 异常
  notice      通知, 模板, 站内消息
  integration 企业微信客户端, 异步推送, 发送日志, 对象存储, 导入导出记录
  dashboard   首页统计
  common      响应, 异常, 拦截器, 菜单
  config      初始化数据, MyBatis Plus, 密码
src/main/resources
  db/migration/mysql  Flyway MySQL 迁移
src/test/java        后端集成测试和单元测试
web/                  React 源码, 构建产物在 web/dist (git 忽略)
web/e2e/              Playwright E2E
ops/monitoring/       Prometheus, Grafana, 告警规则, 日志采集 (可选)
ops/host-monitoring/     宿主机监控 node-exporter (可选, 低优先级)
ops/mysql-monitoring/    MySQL 监控 mysqld-exporter (可选, 低优先级)
ops/prod/             Docker 生产部署 compose 和应用 Dockerfile
ops/test/             Docker 里跑全量测试
ops/nginx/            反向代理配置示例 (宿主机和 Docker 两套)
ops/storage/          本地对象存储
.github/workflows/   CI 和 Release
```

## 开发与工作流

> AI agent 当前只改代码并直接提交、push, 不运行测试, 构建或 CI. 最终用户手动跑全量测试, 见 [AGENTS.md](AGENTS.md).

- [docs/](docs/README.md): 文档索引
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): 模块, 登录/考勤/通知流程
- [docs/TESTING.md](docs/TESTING.md): 测试策略和冒烟清单
- [docs/FRONTEND.md](docs/FRONTEND.md): 前端结构, 设计系统, E2E 选择器
- [docs/MONITORING.md](docs/MONITORING.md): 指标, Prometheus, Grafana, 告警
- [docs/TIMEOUTS.md](docs/TIMEOUTS.md): 所有超时配置和设计原则
- [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md): 部署组件, 上线检查清单, 备份, 待决策事项
- [docs/WECOM.md](docs/WECOM.md): 企业微信集成配置, 用户映射, 失败处理
- [docs/AGENT-WORKFLOW.md](docs/AGENT-WORKFLOW.md): AI agent 任务步骤和常见坑
- [docs/SECURITY.md](docs/SECURITY.md): 认证, 密码, 上传, 密钥
- [docs/DECISIONS.md](docs/DECISIONS.md): 关键决策记录
- [docs/CODING-RULES.md](docs/CODING-RULES.md): 编码约束
- [docs/RELEASE.md](docs/RELEASE.md): 源码仓库和公有压缩包流程
- [WORKFLOW.md](WORKFLOW.md): 强制开发流程, hook, CI, 数据库和提交规则
- [AGENTS.md](AGENTS.md): AI agent 必读规则

首次设置:

```bash
bash scripts/git/install-hooks.sh
cd web && npm ci && cd ..
```

提交前:

```bash
mvn -q -DskipTests compile
```

推送前:

```bash
bash scripts/test/check.sh
```

`check.sh` 会依次执行前端 `npm test`, 前端构建, 检查 `src/main/resources/static` 和 `web/dist` 没有被 git 跟踪, 最后执行后端 `mvn verify`.

CI 在 `.github/workflows/ci.yml`, 打 `v*` tag 时由 `.github/workflows/release.yml` 自动构建并发布 jar.

## 测试

推荐在 Docker 里跑全量测试, 不依赖本机环境: `bash scripts/test/docker-test.sh`, 见 [docs/TESTING.md](docs/TESTING.md). 在 Linux 测试服务器上建议用 `bash scripts/test/test-server.sh`, 同样只需要 Docker, 并带有日志和防重复运行锁, 详见 `docs/TESTING.md`. 下面是用本机环境运行的方式.

后端:

```bash
mvn test
```

完整校验 (测试 + JaCoCo 覆盖率 + 打包):

```bash
mvn -B -ntp verify
```

覆盖率报告:

```text
target/site/jacoco/index.html
```

前端:

```bash
cd web
npm test
npm run build
```

E2E:

```bash
cd web
npm run e2e
```

三档 agent 检查:

```bash
bash scripts/test/agent-check.sh quick
bash scripts/test/agent-check.sh standard
bash scripts/test/agent-check.sh full
```

集成测试需要本机 MySQL 8 和对象存储 (`bash scripts/ops/storage.sh`), 每次运行自动创建临时 schema (`hr_test_<runId>`), Flyway 执行 `db/migration/mysql` 并写入种子数据. 连接参数可用 `HRMS_TEST_DB_HOST` / `HRMS_TEST_DB_PORT` / `HRMS_TEST_DB_USER` / `HRMS_TEST_DB_PASSWORD` 覆盖, 默认 `localhost:3306` 的 `root` 空密码.

## 公有 Release

密码保护的压缩包在单独的公有仓库:

```text
https://github.com/Keal-thas/hr-manager-sys-release
```

压缩包密码由项目所有者单独提供, 不写入仓库.

## 说明

- 仓库不包含原始需求文档和 docx 文件.
- `data/`, `target/`, `web/node_modules/`, `web/dist/`, `src/main/resources/static/` 已在 `.gitignore` 中忽略.
- git 只跟踪源码, 构建产物不提交.
