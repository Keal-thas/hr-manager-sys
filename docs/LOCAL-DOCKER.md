# 本机用 Docker 启动

只需要 Docker, 不用装 JDK, Node, MySQL. 环境定义在 `ops/local/docker-compose.yml`.

## 启动

```bash
docker compose -f ops/local/docker-compose.yml up -d
```

首次启动会下载镜像和依赖, 编译后端并构建前端, 需要等一会. 查看状态和日志:

```bash
docker compose -f ops/local/docker-compose.yml ps
docker compose -f ops/local/docker-compose.yml logs -f backend
docker compose -f ops/local/docker-compose.yml logs -f web
```

等到后端健康检查通过, 前端 Vite 启动后就可以访问.

## 访问地址

| 地址 | 用途 |
|---|---|
| http://localhost:5173/internal/ | 管理端 |
| http://localhost:5173/external/ | 员工手机页 (本机用工号密码登录) |
| http://localhost:8080/swagger-ui.html | 接口文档 |
| http://localhost:9001 | 对象存储控制台, `hrlocal` / `hrlocal-only-secret` |
| 127.0.0.1:13306 | MySQL, `root` / `root`, 库 `hr_dev` |

演示账号: 管理员 `10001` / `Admin1234`, 人事 `10002` / `Hr123456`, 员工 `10003` / `Emp123456`.

## 常用操作

看某个服务日志:

```bash
docker compose -f ops/local/docker-compose.yml logs -f backend
docker compose -f ops/local/docker-compose.yml logs -f mysql
```

停止并删除容器, 数据保留:

```bash
docker compose -f ops/local/docker-compose.yml down
```

只清业务数据, 保留 Maven/npm 依赖缓存:

```bash
docker compose -f ops/local/docker-compose.yml down
docker volume rm hr-local_mysql-data hr-local_storage-data
```

全部删除, 包括依赖缓存:

```bash
docker compose -f ops/local/docker-compose.yml down --volumes
```

改后端代码后重新打包并启动:

```bash
docker compose -f ops/local/docker-compose.yml restart backend
```

## 说明

- 项目名 `hr-local`, 端口只绑本机. 后端显式使用 `SPRING_PROFILES_ACTIVE=local`, 开启种子数据; compose 默认 `HRMS_SEED_DEMO=true` 和 H5 密码登录开关.
- 源码直接挂进容器: 改前端代码热更新; 改后端代码需要重启 `backend` 重新执行 Maven package 和 jar.
- 编译产物 `target` 和 `node_modules` 放在数据卷里, 不会出现在宿主机目录.
- 账号密码是本地固定值, 只能用于本机, 不要带到任何共享环境.
- 想看企业微信自动登录, 需要配置 `HRMS_WECOM_*` 并有真实企业, 见 [WECOM.md](WECOM.md); 本机浏览器预览会自动退回工号密码登录.
- 用 Tailscale Funnel 或其他反向代理访问本地环境时, 只暴露 `5173`: 页面和 `/api` 都走 Vite, `/api` 再由 Vite 代理到后端 `8080`. 本机域名配置不要提交进仓库.
- 和 `scripts/test/docker-test.sh` (跑测试, 项目名 `hr-test`) 互不影响.
- 上线前数据库迁移已合并为单个 `V1__init.sql`; 如果本地 `hr_dev` 是旧版迁移建的, 先执行上面的"只清业务数据"命令重建开发库.
- 首次依赖下载慢时, 可以把 `hr-test_maven-repo` / `hr-test_npm-cache` 的数据卷内容复制到 `hr-local_maven-repo` / `hr-local_npm-cache`, 或配置内网镜像源.
