# 本机用 Docker 启动

只需要 Docker, 不用装 JDK, Node, MySQL. 一条命令起整套环境: MySQL, 对象存储, 后端, 前端.

```bash
bash scripts/dev/docker-local.sh up
```

首次要下载镜像和依赖 (Maven, npm), 耗时几分钟; 依赖放在 Docker 数据卷里, 之后再启动很快.

## 启动后能访问什么

| 地址 | 用途 |
|---|---|
| http://localhost:5173/internal/ | 管理端 |
| http://localhost:5173/external/ | 员工手机页 (企业微信 H5), 本机用工号密码登录 (本地 compose 已打开外网密码登录开关) |
| http://localhost:8080/swagger-ui.html | 接口文档 |
| http://localhost:9001 | 对象存储控制台, `hrlocal` / `hrlocal-only-secret` |
| 127.0.0.1:13306 | MySQL, `root` / `root`, 库 `hr_dev` |

演示账号 (自动灌入): 管理员 `10001` / `Admin1234`, 人事 `10002` / `Hr123456`, 员工 `10003` / `Emp123456`.

## 其他命令

```bash
bash scripts/dev/docker-local.sh logs backend   # 看后端日志, 也可以是 web, mysql, storage
bash scripts/dev/docker-local.sh down           # 停止并删除容器, 数据保留
bash scripts/dev/docker-local.sh clean          # 连数据一起删, 下次从空库开始, 依赖缓存保留
bash scripts/dev/docker-local.sh purge          # 数据和依赖缓存全部删除 (clean room)
```

## 说明

- 环境定义在 `ops/local/docker-compose.yml`, 项目名 `hr-local`. 端口只绑本机. 后端显式启用 `SPRING_PROFILES_ACTIVE=local`; 所有环境启动都必须显式指定 profile, 没有默认 profile.
- 源码直接挂进容器: 改前端代码热更新; 改后端代码需要 `docker compose -f ops/local/docker-compose.yml restart backend`.
- 编译产物 `target` 和 `node_modules` 放在数据卷里, 不会出现在宿主机目录.
- 账号密码是本地固定值, 只能用于本机, 不要带到任何共享环境.
- 想看企业微信自动登录, 需要配置 `HRMS_WECOM_*` 并有真实企业, 见 [WECOM.md](WECOM.md); 本机浏览器预览会自动退回工号密码登录.
- 用 Tailscale Funnel 或其他反向代理访问本地环境时, 只暴露 `5173`: 页面和 `/api` 都走 Vite, `/api` 再由 Vite 代理到后端 `8080`. 本机域名配置不要提交进仓库. 企业微信 H5 的 WebView 兼容性注意事项见 [WECOM.md](WECOM.md) 第 15 节.
- 和 `scripts/test/docker-test.sh` (跑测试, 项目名 `hr-test`) 互不影响.
- 上线前数据库迁移已合并为单个 `V1__init.sql`; 如果本地 `hr_dev` 是旧版迁移建的, 首次用新代码前执行 `bash scripts/dev/docker-local.sh clean` 重建开发库.

## 从零启动的操作记录 (2026-12-15)

起点: 没有任何 `hr-local` 容器和数据卷, 只有宿主机的 Docker 和几个已下载的镜像 (mysql:8.0, maven, node, pgsty/silo).

1. 检查 `3306/8080/9000/9001/5173` 端口都空闲, 没有在跑的相关容器.
2. `bash scripts/dev/docker-local.sh purge`, 确认没有残留的容器和数据卷.
3. `bash scripts/dev/docker-local.sh up`. MySQL 和对象存储先起, 后端在容器里先 `mvn package` 再 `java -jar` 启动, 通过健康检查后再起前端.
4. 第一次从 Maven 中央仓库下载依赖, 只有约 100 KB/s, 等了 9 分钟还没下完. 停掉后, 把测试环境已经缓存的依赖复制进来 (只复用下载缓存, 数据仍然是全新的):

   ```bash
   docker volume create hr-local_maven-repo
   docker run --rm -v hr-test_maven-repo:/from -v hr-local_maven-repo:/to alpine sh -c 'cp -a /from/. /to/'
   ```

   npm 缓存同理 (`hr-test_npm-cache` -> `hr-local_npm-cache`).
5. 再执行 `up`, 约 20 秒就绪.
6. 验证: 四个地址都返回 200; 用演示员工 10003 登录, 并能查到历史考勤.
7. 页面验证: 浏览器打开手机页, 登录, 看列表, 看明细, 手写签字 (这一步在之前用本机后端验证过).

依赖下载慢时, 可以用上面的方式从 `hr-test_*` 数据卷复制缓存; 以后可以考虑把两套环境共用一个依赖缓存卷.
