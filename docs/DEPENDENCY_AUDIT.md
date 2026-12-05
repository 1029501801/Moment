# 依赖安全审计记录

## 2026-12-05

执行命令：

```bash
cd frontend
npm audit --registry=https://registry.npmjs.org --audit-level=high
```

结果：

- 未发现严重或高危漏洞，命令以成功状态退出。
- 发现 4 个中危漏洞，来自 `glob` 和 `minimatch`，位于 `vite-plugin-pwa` 使用的 Workbox 构建链。
- 受影响代码用于生产构建，不进入浏览器运行时包。
- `npm audit fix --force` 会改变 `vite-plugin-pwa` 的主版本；不自动执行跨版本修复。
- 下一次前端依赖升级时复查上游是否已发布兼容修复；在此之前不为此降低现有插件版本。

当前 npm 镜像 `registry.npmmirror.com` 未实现审计 API，因此审计必须临时指定 npm 官方 registry。
