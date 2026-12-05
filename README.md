# Moment

Moment 是一款把复杂待办留在后台、把当前行动放到前台，并以执行时段独占显示和低压力漫游任务为核心的个人任务安排工具。

它首先是单人、跨设备使用的任务代理。用户只负责记录任务与表达时间意图；系统负责在当下只呈现一件值得关注的事，减少任务比较和频繁切换带来的注意力消耗。

## 当前状态

- 产品阶段：1.0 可用实现
- 前端：Vue 3 + TypeScript + Vite + Pinia + UnoCSS，可安装为 PWA
- 后端：Java 21 + Spring Boot 3 + Maven + MyBatis-Plus
- 数据：MySQL 8；自动化测试和本地开发使用 H2
- 同步：服务端为事实来源，SSE 通知其他设备刷新
- 提醒：Web Push 在时段开始时发送一次系统通知
- 账号：单用户私人系统，不开放注册
- 运维：公开健康检查、Docker 健康依赖、每日数据库备份与 CI 质量门

产品决策见 [docs/DECISIONS.md](docs/DECISIONS.md)，正式设计见 [docs/superpowers/specs/2026-12-02-moment-v1-design.md](docs/superpowers/specs/2026-12-02-moment-v1-design.md)。

## 核心规则

- 只输入任务名称即可保存。
- 当前时间落在有效执行时段内时，该任务独占首页焦点。
- 执行时段允许明确确认后暂时离开，不会删除任务或自动完成。
- 首版禁止执行时段重叠和跨午夜。
- 普通任务按最近截止时间排序；无期限普通任务按最早创建时间排序。
- 漫游任务不自动进入首页，只在用户主动抽取时从无执行时段的漫游任务中选择。
- 系统不会自动完成任务，也不会用红色警报或连续催促施压。

## 本地运行

环境要求：Java 21、Maven 3.10+、Node.js 24+ 和 npm 11+。

先启动后端。开发配置使用仓库内被忽略的 H2 文件数据库：

```powershell(ep)
cd D:\e_project\Moment\backend
$env:MOMENT_OWNER_EMAIL='owner@moment.local'
$env:MOMENT_OWNER_PASSWORD='choose-a-local-password'
$env:SPRING_PROFILES_ACTIVE='dev'
mvn -Pdev spring-boot:run
```

再另开powershell启动前端：

```powershell(ep)
cd D:\e_project\Moment\frontend
npm install
npm run dev
```

打开 `http://127.0.0.1:5173`，使用上面设置的单用户账号登录。开发环境不提供默认密码；未设置环境变量时应用会启动，但登录保持禁用。

## 验证

```powershell
cd D:\e_project\Moment\backend
mvn test

cd D:\e_project\Moment\frontend
npm test
npm run typecheck
npm run build
npm run test:e2e
```

Playwright 使用本机 Microsoft Edge，并在需要时复用已经启动的本地前后端。后端测试使用 H2 的 MySQL 兼容模式，因为当前机器没有 Docker。生产数据库兼容性由 Flyway 迁移和 MySQL 编译依赖约束；首次正式部署前仍应在目标 MySQL 环境执行完整冒烟测试。

GitHub Actions 会在 pull request 和 `main` 分支推送时运行 H2 后端测试、MySQL 8.4 集成测试，以及前端测试、类型检查和生产构建。

发布前的依赖审计结果和已知中危构建链问题见 [docs/DEPENDENCY_AUDIT.md](docs/DEPENDENCY_AUDIT.md)。

## 部署

复制 `.env.example` 为 `.env`，填写域名、数据库密码、单用户凭据和 VAPID 密钥。生成 Web Push 密钥：

```powershell
npx web-push generate-vapid-keys
```

然后启动：

```powershell
docker compose up -d --build
```

`web` 容器使用 Caddy 提供 HTTPS、静态 PWA 和 `/api` 反向代理；`backend` 提供 REST 与 SSE；`mysql` 持久化任务和会话。正式使用前必须配置可访问域名，并在 Android 浏览器中安装 PWA 后开启通知。

生产服务器初始化、健康检查、备份恢复、升级回滚和 Android 验收步骤见 [docs/OPERATIONS.md](docs/OPERATIONS.md)。完成部署后使用 [docs/DOGFOOD_LOG.md](docs/DOGFOOD_LOG.md) 进行 7 天真实试用。

## 项目结构

- `frontend/`：Vue PWA、交互界面、离线草稿和 Web Push 订阅
- `backend/`：认证、任务、调度、漫游、SSE、提醒和 Flyway 迁移
- `compose.yaml`：Caddy、Spring Boot 和 MySQL 的部署编排
- `docs/`：产品摘要、术语、决策记录和实施设计

## 1.0 不做

多人协作、公开注册、密码找回、TickTick 历史数据导入、循环任务、完整日历、标签、项目、子任务、统计、社交、AI 自动规划、离线写入队列和系统级应用屏蔽。

系统通知是“尽力及时”，不是闹钟级实时保证。即使通知权限被拒绝或推送延迟，首页仍以服务端时间正确切换状态。
