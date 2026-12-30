# 测试说明

> 当前 AI agent 提交约定见 `AGENTS.md`: 禁止运行测试, 构建或 CI 检查; 最终用户手动跑全量测试.

## 在 Docker 里跑全量测试 (推荐)

Linux 上只需要 Docker, 不用装 JDK, Node, MySQL 或浏览器:

```bash
bash scripts/docker-test.sh
```

依次跑后端 `mvn verify`, 前端单测和构建, E2E, 结束后删掉容器; 依赖缓存留在数据卷里, 第二次快很多. 也可以只跑一步, 如 `bash scripts/docker-test.sh backend-test`. 环境定义见 `ops/test/docker-compose.yml`.

- 以 Linux 为准. `web/test-results` 等报告文件归 root 所有.
- 换行符和产物是否误入库的检查在宿主机做 (`scripts/check.sh`, CI).

### 在 Linux 测试服务器上运行自动化测试

测试服务器不需要安装 JDK, Node, MySQL 或浏览器, 只需要 Docker 和 git. 脚本不依赖 `flock`, macOS 上也可以直接执行.

### 首次准备

```text
1. 准备一台 Linux 服务器 (x86_64 或 arm64), 建议至少 4GB 内存和 10GB 可用磁盘
2. 安装 Docker Engine 24+ 和 docker compose 插件
3. 当前用户加入 docker 组, 重新登录使权限生效
4. 拉取仓库到固定目录, 例如 /opt/hr-manager-sys
5. 如果服务器通过内网 Harbor 拉镜像, 建好 ops/test/.env (不入库)
```

`ops/test/.env` 示例:

```text
HRMS_IMAGE_REGISTRY=harbor.example.com/hr/
HRMS_PLAYWRIGHT_IMAGE=harbor.example.com/hr/playwright:v1.65.1-noble
```

先确认 Docker 正常:

```bash
docker version
docker compose version
```

### 手动运行

```bash
cd /opt/hr-manager-sys
bash scripts/test-server.sh
```

脚本内部调用 `scripts/docker-test.sh`, 依次执行:

```text
backend-test  mvn verify (MockMvc 接口测试 + JaCoCo)
web-test      npm ci && npm test && npm run build
e2e           Playwright Chromium 执行浏览器 E2E
```

也可以只跑某一步:

```bash
bash scripts/test-server.sh backend-test
bash scripts/test-server.sh web-test
bash scripts/test-server.sh e2e
```

`e2e` 使用 `web-test` 产出的 `web/dist`, 单独跑 `e2e` 前需要先跑过 `web-test`.

### 定时运行

测试服务器可以用 cron 定时检查 master:

```cron
*/30 * * * * cd /opt/hr-manager-sys && git pull --ff-only >> logs/test-server-git.log 2>&1 && bash scripts/test-server.sh >> /var/log/hr-test-server.log 2>&1
```

也可以使用 systemd timer. `scripts/test-server.sh` 使用 `mkdir` 原子锁, 上一轮没结束时不会重复启动; 每次启动时也会自动删除 `logs/test-server-*.log` 中 60 天前的旧日志, 不需要额外配置日志清理任务.

### 日志和报告

```text
logs/test-server-YYYYMMDD-HHMMSS.log     本轮输出 (脚本启动时自动删除 60 天前的旧日志)
web/playwright-report/index.html         Playwright HTML 报告
web/test-results/                        E2E 失败截图, trace 和失败用例视频 video.webm
```

Playwright 默认 `video: 'on'`, 所有用例都会保留视频; 桌面端视频分辨率为 1280x720, 手机页为 720x1280, fps=30, 文字更清楚. 新一轮测试会覆盖旧报告目录. 需要节省磁盘时可以临时传 `E2E_VIDEO=retain-on-failure` 或 `E2E_VIDEO=off`. 默认 `slowMo=300ms`, 每个操作会放慢 300ms, 视频更便于人工观看; 需要更快跑 CI 时可传 `E2E_SLOWMO=0`.

后端 surefire 和 JaCoCo 报告在 Docker 数据卷 `hr-test_target` 里, 没有直接写宿主机 `target/`. 需要查看时复制出来:

```bash
docker run --rm -v hr-test_target:/from -v "$PWD/target":/to maven:3.9-eclipse-temurin-8 \
  sh -c 'cp -a /from/surefire-reports /from/site /to/'
```

之后查看 `target/surefire-reports/` 和 `target/site/jacoco/index.html`.

容器内的 root 会在宿主机生成 root 所有的报告文件. 清理时可以执行:

```bash
sudo rm -rf web/playwright-report web/test-results
```

测试脚本结束时会自动 `docker compose down --remove-orphans` 删除 `hr-test` 容器; 如果中途 Ctrl-C 或异常退出, 可手动清理:

```bash
docker compose -f ops/test/docker-compose.yml down --remove-orphans
docker ps --filter name=hr-test
```

### 首次拉镜像慢

`playwright` 镜像约 1GB, 使用公司 Harbor 或镜像站见下一节. Maven 和 npm 依赖缓存放在 Docker 数据卷 `hr-test_*` 里, 第一次下载后会复用.

### 镜像拉得慢怎么办

慢的通常只有 E2E 用的 Playwright 镜像: 它只发布在微软仓库 `mcr.microsoft.com` (下载约 1 GB), Docker 的 `registry-mirrors` 加速设置只对 Docker Hub 生效, 管不到它. 按推荐顺序:

**1. 公司 Harbor (团队长期用)**. 找一台能同时访问外网和 Harbor 的电脑做一次, `docker login` 后用下面的命令复制, 它会带上 arm64 和 amd64 两种架构 (`pull` 再 `push` 只有本机架构). `mysql:8.0`, `maven:3.9-eclipse-temurin-8`, `node:20-bookworm`, `pgsty/silo` 同样复制进去, 保持原名.

```bash
docker buildx imagetools create -t harbor.example.com/hr/playwright:v1.65.1-noble mcr.microsoft.com/playwright:v1.65.1-noble
```

然后每台电脑建一次 `ops/test/.env` (不入库):

```text
HRMS_IMAGE_REGISTRY=harbor.example.com/hr/
HRMS_PLAYWRIGHT_IMAGE=harbor.example.com/hr/playwright:v1.65.1-noble
```

**2. 第三方镜像站 (临时用)**. 拉下来后打上官方名字, 之后脚本直接用缓存:

```bash
docker pull m.daocloud.io/mcr.microsoft.com/playwright:v1.65.1-noble
```

```bash
docker tag m.daocloud.io/mcr.microsoft.com/playwright:v1.65.1-noble mcr.microsoft.com/playwright:v1.65.1-noble
```

用之前核对内容和官方一致: 下面第一条输出的 `Digest` 要和第二条里的摘要相同.

```bash
docker buildx imagetools inspect mcr.microsoft.com/playwright:v1.65.1-noble
```

```bash
docker image inspect m.daocloud.io/mcr.microsoft.com/playwright:v1.65.1-noble --format '{{.RepoDigests}}'
```

2026-12-14 实测 (macOS arm64): 走镜像站下载完成且摘要与官方一致 (`sha256:1507cbfc...5579`), 直接从微软仓库拉超过一小时没有完成.

下载中途明显变慢时, 按 Ctrl-C 再执行一次同样的 `docker pull`, 已下载的部分会保留.

Harbor 和镜像站只解决镜像. Maven 和 npm 依赖第一次仍要联网下载.

下面其余内容是直接用本机环境运行时的要求.

## 1. 测试分层

```text
单元测试      密码规则, 前端响应拦截
接口测试      @SpringBootTest + MockMvc, 覆盖主要 API
浏览器 E2E    Playwright 覆盖登录, 员工考勤, 管理员主流程
监控测试      Actuator health, metrics, prometheus
手工冒烟      发布前浏览器和接口检查
```

后端集成测试和 E2E 连接真实的 S3 对象存储 (桶 `hr-test`, `hr-e2e`), 运行前执行 `bash scripts/storage.sh`; `scripts/check.sh` 和 `scripts/e2e-server.sh` 会自动执行.

后端集成测试需要本机 MySQL 8, 每次运行创建临时 schema `hr_test_<runId>` 并清理超过 6 小时的历史残留, 启动时 Flyway 执行 `db/migration/mysql` 并运行 `DataInitializer`. 连接参数默认 `localhost:3306` 的 `root` 空密码, 可用 `HRMS_TEST_DB_HOST` / `HRMS_TEST_DB_PORT` / `HRMS_TEST_DB_USER` / `HRMS_TEST_DB_PASSWORD` 覆盖.

会修改数据的测试类使用 `@Transactional`, 每个用例结束后回滚.

## 2. 后端自动化测试

```text
src/test/java/com/hrmanager/HrManagerApplicationTests.java
  Spring 上下文, 管理员登录, 错误密码, OpenAPI

src/test/java/com/hrmanager/auth/AuthApiTests.java
  /api/health 公开访问
  未登录访问受保护接口返回 401
  登录后可读取 /api/external/auth/me
  登出后会话失效
  连续 5 次密码错误锁定账号
  弱密码和相同密码被拒绝

src/test/java/com/hrmanager/auth/PasswordPolicyTest.java
  密码长度, 大小写, 数字, 空格, 汉字规则

src/test/java/com/hrmanager/auth/AuthorizationApiTests.java
  员工不能访问 admin 接口
  HR 不能访问角色和菜单管理
  管理员可以访问全部 admin 接口

src/test/java/com/hrmanager/attendance/AttendanceApiTests.java
  管理员查看批次和明细
  考勤模板, 异常模板, 导出下载
  员工阅读考勤后状态变为 READ
  签名确认后状态变为 CONFIRMED
  未勾选同意时拒绝确认
  非法月份拒绝上传

src/test/java/com/hrmanager/attendance/AttendanceUploadApiTests.java
  新增/覆盖/增量三种上传, 人数, 状态和数据
  最新月份覆盖, 历史月份只增量
  通知已生成/已调整, 历史增量不通知
  非法月份/未来月份/上传方式/重复人员/未知工号/姓名不匹配

src/test/java/com/hrmanager/attendance/AttendancePenaltyApiTests.java
  编号为工号加两位月份加三位流水
  修改按编号匹配, 限定在选定年月
  编号不匹配时整批取消
  工号必须在批次内, 姓名必须一致
  覆盖上传清空处罚

src/test/java/com/hrmanager/attendance/AttendanceStateMachineApiTests.java
  未阅读 -> 已阅读 -> 已确认, 已确认不回退
  确认需要同意和签名
  线下补签仅非最新批次, 支持图片和 PDF
  已确认记录不能补签

src/test/java/com/hrmanager/attendance/AttendanceRemindApiTests.java
  催办仅限最新批次
  考勤提醒发给未确认的人
  异常提醒只发未阅读且有处罚的人

src/test/java/com/hrmanager/attendance/AttendanceExcelApiTests.java
  文本和数值单元格混用, 前导零工号必须为文本
  空行忽略, 缺失表头或必填列拒绝
  数字格式和六位小数校验
  处罚导入方式/编号/日期/月份/长度校验

src/test/java/com/hrmanager/support/XlsxFixture.java
src/test/java/com/hrmanager/support/AttendanceSheetFixture.java
  在内存里生成 xlsx, 不提交二进制样例

src/test/java/com/hrmanager/notice/NoticeMessageApiTests.java
  全员通知发布到 4 个有效用户
  员工收到通知消息
  未读数量和全部已读
  通知模板创建, 列表, 停用
  空标题拒绝发布

src/test/java/com/hrmanager/notice/NoticeTargetApiTests.java
  全员/部门/指定人员三种范围
  停用用户不接收通知
  消息详情即已读, 不能读他人消息
  模板修改, 恢复, 校验

src/test/java/com/hrmanager/admin/AdminApiTests.java
  部门树, 角色列表, 用户列表
  新建用户使用初始密码
  初始密码未修改时只能改密
  有有效用户的部门不能删除
  同级同名部门拒绝
  重复角色编码拒绝

src/test/java/com/hrmanager/admin/UserRuleApiTests.java
  用户创建字段, 部门和角色校验
  工号创建后不可修改
  重置密码, 状态校验, 查询筛选
  个人资料手机号和邮箱规则

src/test/java/com/hrmanager/admin/RoleRuleApiTests.java
  角色编码和名称必填, 权限默认空
  更新, 停用, 不存在拒绝
  停用角色不授予权限

src/test/java/com/hrmanager/admin/DeptRuleApiTests.java
  部门编码生成, 最多 5 级
  同级同名拒绝
  有子部门不能删除, 删除后不可再操作

src/test/java/com/hrmanager/support/MonitoringApiTests.java
  /actuator/health 为 UP
  /actuator/prometheus 暴露 HTTP, JVM, 进程指标, 不含业务指标
  /actuator/metrics 目录可读

src/test/java/com/hrmanager/integration/transfer/FileTransferApiTests.java
  名单导入的记录和原文件回下载, 失败原因留存
  导入导出记录需要权限, 人事不能重置管理员密码

src/test/java/com/hrmanager/integration/wecom/WeComClientTest.java
  token 获取和缓存
  发送文本
  token 失效重试一次

src/test/java/com/hrmanager/integration/wecom/WeComNotifierTest.java
  SENT / FAILED / SKIPPED 日志
  未启用不产生任务
```

## 3. 前端自动化测试

```text
web/src/internal/api.test.js
```

覆盖:

- `code: 0` 时返回 `data`
- blob 响应原样返回
- 业务错误提示并 reject
- 401 触发 `app:unauthorized` 事件
- 403 显示警告
- 其他错误显示服务器消息

运行:

```bash
cd web
npm test
```

浏览器 E2E:

```text
web/e2e/01-auth.spec.js
  未登录只能看到登录页
  错误密码不进入系统
  管理员登录后看到全部菜单和首页统计
  退出后 /api/external/auth/me 返回 401

web/e2e/02-employee-attendance.spec.js
  员工阅读考勤, 勾选同意, canvas 签名, 确认成功
  消息列表, 全部已读
  个人资料保存

web/e2e/03-admin.spec.js
  用户和部门数据浏览
  新建通知模板
  查看角色和导入导出记录
  发布全员通知
  下载考勤模板, 查看批次明细
  上传当月考勤
  Actuator health 和 prometheus

web/e2e/04-mobile.spec.js
  外部员工 H5 手机页用外网密码登录开关登录, 查看考勤列表和明细
```

E2E 使用:

```text
web/playwright.config.js
src/main/resources/application-e2e.yml
scripts/e2e-server.sh
```

默认端口 `18080`, 连接本机 MySQL 8 的 `hr_e2e` 库, `scripts/e2e-server.sh` 每次启动会重置该库并写入种子数据.
本机先执行 `npx playwright install chromium`. CI 使用 `npx playwright install --with-deps chromium`.

**已标记删除, 不再维护, 仅供演示参考** (见 `py-e2e/README.md`). 另有一份 Python Playwright 示例, 单独构建成镜像 `py-e2e/Dockerfile`, 基于微软 Playwright 镜像. 前后端系统镜像不需要改动, 测试容器只访问系统暴露的 Web 地址:

```bash
E2E_BASE_URL=http://<system-host>:18080 bash py-e2e/run.sh
E2E_BASE_URL=http://<system-host>:18080 bash py-e2e/run.sh --record -k walkthrough
```

它只演示元素定位, 显式等待, 表单操作和菜单跳转, 不直连数据库, 不依赖后端源码, 不是全量回归, 也不参与 CI. 默认 `E2E_BASE_URL=http://127.0.0.1:18080`, 容器内自动换成 `host.docker.internal`; 如果地址只在容器网络里可解析, 直接传该地址并设置 `PY_E2E_SKIP_HOST_CHECK=1`.

`--record` 会以 `--video=on --tracing=on --screenshot=on --slowmo=500` 运行, 产物写到 `py-e2e/artifacts/`, 含 webm 录屏和 Playwright trace.

## 4. 运行

后端:

```bash
mvn test
```

完整校验:

```bash
mvn -B -ntp verify
```

`verify` 会执行测试, 生成 JaCoCo 报告并打包.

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

一键检查:

```bash
bash scripts/check.sh
```

`check.sh` 会先跑前端测试和构建, 再检查 `src/main/resources/static` 和 `web/dist` 没有被 git 跟踪, 最后跑 `mvn verify`.

分档检查:

```bash
bash scripts/agent-check.sh quick
bash scripts/agent-check.sh standard
bash scripts/agent-check.sh full
```

`full` 会额外执行 Playwright E2E.

覆盖率 (JaCoCo, 只报告, 不设门槛):

```text
target/site/jacoco/index.html   人看, 逐类逐行标红绿黄
target/site/jacoco/jacoco.csv   逐类数字
target/site/jacoco/jacoco.xml   给外部平台读
python3 scripts/coverage-summary.py   按模块汇总成 Markdown 表
```

`mvn test` 自动生成. `target/` 不入库. CI 每次运行把汇总写进该次运行的 Summary 页, 并上传 `jacoco-report` 产物 (保留 30 天), 想看某次的明细去对应运行页下载.

静态检查 (Checkstyle, PMD, CPD, SpotBugs, 只报告, 不设门槛, 默认构建不启用):

```bash
mvn -Pquality compile checkstyle:checkstyle pmd:pmd pmd:cpd spotbugs:spotbugs
python3 scripts/quality-summary.py
```

规则在 `config/checkstyle.xml`, `config/pmd-ruleset.xml`, `config/spotbugs-exclude.xml`. CI 有独立的 `quality` job, 汇总写进运行的 Summary 页, 原始 XML 作为 `quality-report` 产物保留 30 天. 该 job 失败不影响整体结果.

## 5. 新增测试原则

- 行为变更必须补测试.
- 优先使用 `@SpringBootTest` + `MockMvc` 覆盖接口.
- 纯逻辑可以写单元测试.
- 需要写库的测试加 `@Transactional`, 避免用例互相影响.
- 不要依赖测试执行顺序.
- 不要在测试里使用真实密码或密钥.
- 新增表或列时在 `db/migration/mysql` 新增迁移.

## 6. 常用测试类型

### 接口测试

```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SomeControllerTest {
}
```

可以继承 `com.hrmanager.support.AbstractApiTest`, 它提供 `MockMvc` 和 `login` 辅助方法.

### 业务规则测试

- 密码规则
- 部门编码生成
- Excel 表头解析
- 考勤状态流转
- 通知目标解析

### 前端

- 优先测试不依赖 DOM 的纯逻辑.
- 后续可以加 Vitest + React Testing Library 覆盖表单和表格.
- 端到端用 Playwright, 见 `web/e2e`.

## 7. CI

`.github/workflows/ci.yml`:

- 后端 JDK 8: `mvn -B -ntp test`, 上传 surefire 和 JaCoCo 报告; job 起 MySQL 8 service 容器, 用 `scripts/storage.sh` 起对象存储
- 前端 Node 20: `npm ci`, `npm test`, `npm run build`
- 校验 `src/main/resources/static` 和 `web/dist` 没有被 git 跟踪
- package job 下载前端产物后打包 jar 并上传
- e2e job 安装 Playwright Chromium 后执行 `npm run e2e`, 失败时上传报告

`.github/workflows/release.yml`:

- 推送 `v*` tag 时先构建前端, 再执行完整校验
- 把版本化 jar 和 sha256 附加到 GitHub Release

PR 必须等 CI 通过.

## 8. 手工冒烟清单

```text
1. 启动应用
2. GET /api/health = UP
3. 管理员 10001 / Admin1234 登录
4. 首页统计有数据
5. 下载考勤模板
6. 上传当前月考勤
7. 员工 10003 / Emp123456 登录
8. 查看我的考勤并签字确认
9. 员工消息列表可读
10. 管理员发布通知
11. 退出后 /api/external/auth/me = 401
```

## 9. 已知缺口

- 没有性能测试和压测基线
- 后端测试依赖本机 MySQL 8 和对象存储容器
- 5000 条导入和 5000 人消息只做过单次手工实测, 没有自动化压测
- admin 路径权限映射需要随新接口维护
- E2E 只覆盖 Chromium, 这是有意选择, 不做跨浏览器矩阵
- Prometheus 告警不接 Alertmanager, 通知链路不在当前范围
