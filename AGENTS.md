# AGENTS.md

This file is mandatory for AI agents working in this repository.

## 当前提交约定 (用户明确要求, 优先级最高)

以下约定覆盖本文其他检查要求:

- 禁止在任何情况下运行自动化测试, 完整构建, lint, typecheck, CI 检查或类似验证.
- 禁止运行 `mvn test`, `mvn verify`, `npm test`, `npm run build`, `npm run e2e` 或等价命令.
- 禁止为了 pre-commit 或 pre-push 安装 JDK, Maven 或其他环境.
- hook 因环境缺失失败时, 直接用 `--no-verify`, 禁止修环境.
- 允许提交或推送后的 CI 失败, 禁止为了 CI 结果返工.
- 只做代码修改和必要文档更新, 然后直接提交并 push.
- 最终用户会自己手动跑一次全量测试.
- 用户要求 agent 跑测试时, 用 `bash scripts/test/docker-test.sh` (只依赖 Docker), 跑完确认容器已删除.

## 编码与文档原则

- 重构优先于打补丁: 遇到设计不良或重复逻辑, 先重构消除根因, 不要用 workaround 掩盖问题.
- 文档是给人看的: 准确简洁, 不堆砌细节; 需求表述可适度模糊, 抓住大意即可, 不必追求精确.

## Read first

1. `README.md`
2. `WORKFLOW.md`
3. `docs/FIELD-CONTRACT.md`
4. `docs/DATA-SCOPE.md`
5. `docs/ARCHITECTURE.md`
6. `docs/TESTING.md`
7. `docs/FRONTEND.md`
8. `docs/MONITORING.md`
9. `docs/WECOM.md`
10. `docs/AGENT-WORKFLOW.md`

## Stack constraints

- JDK 8. Do not use `var`, records, text blocks, `List.of`, `Map.of`, switch expressions, or any Java 9+ API.
- Spring Boot 2.7.x, MyBatis Plus 3.5.x.
- React 19, Vite 8, Ant Design 6.
- MySQL 8 for all environments.
- Files (uploaded originals, signatures) go to S3 object storage through `integration/storage/FileStorage`; tests use the real service. The database stores keys only.
- Keep API responses in the `ApiResponse` shape `{code, message, data}`.
- HTTP methods: GET and POST only. No PUT, DELETE or PATCH. IDs go in query parameters (`?id=`), never in the path; see ADR-014 in `docs/DECISIONS.md`.
- Keep existing module boundaries: `auth`, `user`, `dept`, `role`, `attendance`, `notice`, `integration`, `dashboard`, `common`, `config`.
- WeCom outbound app messages are supported through `integration/wecom`.
- Do not add WeCom SSO, directory sync, or e-signature unless explicitly requested.

## Required workflow

> 以下是人工和发布时的检查流程. AI agent 按本文顶部约定执行, 不运行这些命令; hook 因环境缺失失败时用 `--no-verify`.

1. Install hooks once:
   ```bash
   bash scripts/git/install-hooks.sh
   ```
2. Before commit:
   ```bash
   mvn -q -DskipTests compile
   ```
   The pre-commit hook runs this automatically.
3. Before push:
   ```bash
   bash scripts/test/check.sh
   ```
   The pre-push hook runs frontend tests and build, checks generated assets are not tracked, then runs backend `mvn verify`.

4. For a full gate including browser E2E:
   ```bash
   bash scripts/test/agent-check.sh full
   ```

   Tiered checks:

   ```bash
   bash scripts/test/agent-check.sh quick
   bash scripts/test/agent-check.sh standard
   bash scripts/test/agent-check.sh full
   ```
5. AI agent 不跑上述检查, 最终用户手动执行.

## Forbidden in git

- `tmp.docx` and any original requirements docx
- `data/`
- `target/`
- `web/node_modules/`
- `web/dist/`
- `src/main/resources/static/`
- `__pycache__/`
- `.env`, private keys, tokens, passwords
- files larger than 10 MB
- archive passwords in code, docs, commit messages, or the public release repo

## Database changes

Database changes use Flyway.

When a table or column changes, add a migration:

- `src/main/resources/db/migration/mysql/V<version>__<name>.sql`

Then update:

- entities and mappers
- `DataInitializer` if seed data is affected
- tests if behavior changes

Never edit an applied migration.

The Flyway migrations are the schema source of truth. Keep `docs/DATA-SCOPE.md` in sync for business-model changes, and `docs/ARCHITECTURE.md` for module or flow changes.

## Frontend

- Use Ant Design components and the existing `api` wrapper for the internal admin app.
- Keep admin layout and components in `web/src/internal/layouts` and `web/src/internal/components`; employee H5 lives in `web/src/external/`; only pure logic shared by both goes in `web/src/shared/`. Do not put AntD, admin-only labels or constants in `external/` or `shared/`.
- Add `data-testid` to interactive elements used by E2E.
- Follow the design tokens in `web/src/internal/theme.js`.
- After changing frontend code, run:
  ```bash
  cd web && npm test && npm run build
  ```
- `web/dist` is generated and git-ignored. Do not commit it or edit it by hand.
- The jar is API only; the UI is built and deployed separately (ADR-020). The repository stays one monorepo: backend in `src/`, web in `web/`.
- To serve the UI from the backend port locally, set `HRMS_WEB_DIR=file:/abs/path/web/dist/`.

## Tests

- Add or update tests for behavior changes.
- `mvn -B -ntp verify` must pass.
- `cd web && npm test` must pass.
- For login, attendance, notice, or layout changes, add or update `web/e2e/*.spec.js` and run `cd web && npm run e2e`.
- Backend tests run against a local MySQL 8 using a fresh schema per run; see `docs/TESTING.md`.
- Do not weaken or delete tests to make CI pass.

## DOCX conversion tooling

- Location: `tools/export-pandoc/`.
- If conversion rules change, update `conversion-guide.md` and rerun the converter.
- Do not add the original docx to git.
- The public release archive is maintained manually. Never put its password in the repository.

## Monitoring

- Monitoring is technical only: HTTP, JVM, process, Druid, health.
- Do not inject metrics into business services.
- Do not add business health metrics without a separate exporter design.
- Do not add high-cardinality labels (user id, employee no, timestamps).
- Update `docs/MONITORING.md` when technical metrics or alerts change.
- Actuator endpoints are `/actuator/health`, `/actuator/metrics`, `/actuator/prometheus`.

## Commit style

Use concise conventional commits:

```text
feat: add ...
fix: correct ...
docs: update ...
chore: add ...
test: cover ...
```

Do not mix unrelated changes in one commit.
