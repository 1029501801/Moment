# Moment 生产运维手册

本手册适用于单人自用的 Moment 1.0。生产环境使用香港或海外 Ubuntu 24.04 LTS VPS、独立域名、Docker Compose、MySQL 8 和 Caddy HTTPS，不采用中国大陆备案或 CDN 代理方案。

## 1. 发布前条件

- VPS：至少 2 vCPU、4 GB 内存、40 GB 磁盘。
- 域名：已配置一个 `A` 记录指向 VPS 公网 IPv4。不要先启用 Cloudflare 等代理，Caddy 需要直接完成 HTTP-01 或 TLS-ALPN 验证。
- 防火墙：允许 TCP 22、80、443；其他入站端口关闭。
- 访问：使用 SSH 密钥登录，禁用密码登录和 root 远程登录。
- 本机：Node.js 24，用于生成 VAPID 密钥。

## 2. 初始化服务器

安装系统更新、防火墙和 Docker Engine：

```bash
sudo apt-get update
sudo apt-get upgrade -y
sudo apt-get install -y ca-certificates curl unattended-upgrades ufw
sudo dpkg-reconfigure -plow unattended-upgrades
sudo ufw allow OpenSSH
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw enable
```

按照 Docker 官方 Ubuntu 安装文档安装 Docker Engine、Buildx 和 Compose 插件。安装完成后确认：

```bash
docker version
docker compose version
```

## 3. 配置与首次部署

把仓库部署到 `/opt/moment`，然后创建生产配置：

```bash
cd /opt/moment
cp .env.example .env
chmod 600 .env
mkdir -p /var/backups/moment
chmod 700 /var/backups/moment
chmod 700 scripts/*.sh
```

填写 `.env`：

- `DOMAIN`：指向这台 VPS 的完整域名。
- `DB_NAME`、`DB_USER`：保持独立命名。
- `DB_PASSWORD`、`MYSQL_ROOT_PASSWORD`：分别生成长随机密码，不得复用。
- `MOMENT_OWNER_EMAIL`：登录邮箱，最多 100 字符。
- `MOMENT_OWNER_PASSWORD`：至少 12 字符的长密码。
- `MOMENT_OWNER_TIMEZONE`：默认 `Asia/Shanghai`。
- `VAPID_PUBLIC_KEY`、`VAPID_PRIVATE_KEY`：由下一条命令生成。
- `VAPID_SUBJECT`：可用的 `mailto:` 地址。

生成 VAPID 密钥：

```bash
npx web-push generate-vapid-keys
```

启动并检查服务：

```bash
cd /opt/moment
docker compose up -d --build
docker compose ps
./scripts/smoke-https.sh YOUR_DOMAIN
```

脚本会检查 PWA 根页面、健康 JSON、未登录 API 和唯一 HSTS 响应头。任一项失败时先查看 `docker compose logs backend web`，不要继续做手机验收。

## 4. 备份与恢复

每日备份使用 MySQL 一致性逻辑导出、压缩和保留策略：

```bash
cd /opt/moment
BACKUP_DIR=/var/backups/moment ./scripts/backup-mysql.sh
```

脚本默认保留 7 份日备份和 4 份周备份。将任务加入 root 的 crontab：

```cron
30 2 * * * cd /opt/moment && BACKUP_DIR=/var/backups/moment ./scripts/backup-mysql.sh >> /var/log/moment-backup.log 2>&1
```

每次部署前先立即执行一次备份。至少每周把最新周备份下载到自己的电脑：

```bash
scp YOUR_USER@YOUR_SERVER:/var/backups/moment/weekly/*.sql.gz ./
```

恢复演练会在 MySQL 中创建临时数据库、导入指定备份、查询任务表和 Flyway 记录，然后删除临时数据库：

```bash
cd /opt/moment
./scripts/verify-backup.sh
```

也可以指定文件：

```bash
./scripts/verify-backup.sh /var/backups/moment/daily/moment-YYYYMMDDTHHMMSS+0800.sql.gz
```

输出必须同时包含 `Restore verified` 和成功迁移数量。备份包含账号哈希、任务和推送订阅信息，不得上传到公共仓库或公开网盘。

## 5. 升级与回滚

升级前：

```bash
cd /opt/moment
./scripts/backup-mysql.sh
git pull --ff-only
docker compose up -d --build
docker compose ps
```

数据库迁移只向前执行。如果新版本健康检查失败，先查看日志并恢复到上一个代码提交；如果涉及不兼容迁移，必须先用已验证备份恢复数据库。不要在未备份的情况下删除 Docker volume。

## 6. Android 与跨设备验收

1. 在 Android Chrome 打开生产域名，登录后安装 PWA。
2. 在 PWA 内开启通知，并确认浏览器权限为允许。
3. 在电脑修改任务，手机若已打开应通过 SSE 刷新。
4. 创建一个约两分钟后开始的执行时段，确认每台已订阅设备最多收到一次通知。
5. 在线创建任务、断网后编辑草稿、恢复网络后保存，确认草稿保留且不会伪报成功。
6. 重启后端和 MySQL 容器，确认任务和登录会话仍然存在。

## 7. 发布验收

- `https://YOUR_DOMAIN/api/actuator/health` 返回 `UP`。
- 未登录访问业务接口返回 401。
- Caddy 自动签发和续期 HTTPS 证书。
- 登录 Cookie 含 `Secure`、`HttpOnly` 和 `SameSite=Lax`。
- 手机与电脑看到同一任务和完成状态。
- 执行时段开始时每台订阅设备只收到一次通知。
- 备份恢复演练成功。
- 容器重启后数据不丢失。
- 依赖审计没有未处理的高危或严重问题；已知风险见 `docs/DEPENDENCY_AUDIT.md`。

完成以上检查后才开始 7 天真实试用，并使用 `docs/DOGFOOD_LOG.md` 记录卡点。
