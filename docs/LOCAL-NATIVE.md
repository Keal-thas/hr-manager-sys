# 本机无 Docker 开发

不使用应用和数据库容器, 直接在本机运行 JDK, Maven, Node 和 MySQL 8. 另一种本地开发方式是 [Docker 方式](LOCAL-DOCKER.md).

## 1. 准备

需要:

- JDK 8 (Maven enforcer 要求 `1.8.x`)
- Maven 3.9+
- Node.js 20+
- MySQL 8, 本机 `localhost:3306`, 用户 `root`, 空密码
- S3 协议对象存储

MySQL 连接可用环境变量覆盖:

```bash
export HRMS_DB_HOST=localhost
export HRMS_DB_PORT=3306
export HRMS_DB_NAME=hr_dev
export HRMS_DB_USERNAME=root
export HRMS_DB_PASSWORD=
```

`local` profile 会在首次连接时自动创建 `hr_dev` 库, 所以数据库账号需要有建库权限.

### 对象存储

应用只走 S3 协议, 不会把文件写到本地目录. 无 Docker 开发需要准备一个 S3 兼容服务, 例如公司现有的 S3/MinIO/Silo, 并设置:

```bash
export HRMS_S3_ENDPOINT=http://127.0.0.1:9000
export HRMS_S3_ACCESS_KEY=...
export HRMS_S3_SECRET_KEY=...
export HRMS_S3_BUCKET=hr-files
export HRMS_S3_REGION=us-east-1
```

如果本机没有现成的 S3 服务, 也可以用仓库里的 silo 容器:

```bash
bash scripts/ops/storage.sh
```

注意: 这一条仍然需要 Docker; 它只用于对象存储, 后端, 前端和 MySQL 都不在 Docker 里.

## 2. 启动后端

在仓库根目录执行:

```bash
mvn clean -DskipTests package
java -jar target/hr-manager-sys-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

需要追加演示数据时:

```bash
HRMS_SEED_DEMO=true java -jar target/hr-manager-sys-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

后端只提供接口, 默认端口 `8080`.

## 3. 启动前端

另开一个终端:

```bash
cd web
npm ci
npm run dev
```

Vite 启动在 `http://localhost:5173`, 把 `/api` 代理到后端 `8080`.

访问:

```text
http://localhost:5173/internal/   管理端
http://localhost:5173/external/   员工手机页
```

不启动 Vite 时, 也可以构建 `web/dist` 后设置 `HRMS_WEB_DIR=file:.../web/dist/` 让后端 8080 临时托管页面.

## 4. 地址和账号

```text
后端接口   http://localhost:8080
接口文档   http://localhost:8080/swagger-ui.html
监控       http://localhost:8080/actuator/health
```

默认账号:

```text
管理员 10001 / Admin1234
人事   10002 / Hr123456
员工   10003 / Emp123456
员工   10004 / Emp123456
```

## 5. 和 Docker 方式的区别

| 项目 | 有 Docker | 无 Docker |
|---|---|---|
| 后端 | 容器里 Maven package + jar | 宿主机 JDK 8 + Maven + jar |
| 前端 | Vite 容器 | 宿主机 Node + Vite |
| MySQL | 容器, 持久卷 `hr_dev` | 本机 MySQL 8, 库 `hr_dev` |
| 对象存储 | silo 容器 | 外部 S3; 或单独启动 silo 容器 |
| 启动方式 | `docker compose -f ops/local/docker-compose.yml up -d` | 多个终端命令分别启动 |
