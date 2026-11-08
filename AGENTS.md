# 项目工作指南

## 开始工作
- 本仓库是 TenantFlow Console，Vue 3 / Vite 前端 + Spring Boot 后端的多租户管理系统骨架。
- 先读 `docs/项目架构.md` 和 `docs/开发记录.md`，再检查 `git status --short` 和本次任务相关的最新代码；无需默认通读整个仓库。
- 笔记是帮助定位的摘要，实际代码和当前配置优先。检查记录的基线提交是否已变化，不把历史运行状态当成当前状态。
- 使用中文与用户交流；界面现有中日文混用，修改时保留所在页面的语言风格，除非用户要求调整。

## 常用命令
- 前端安装：`npm install --legacy-peer-deps`（本机安装记录见开发记录）。
- 开发：`npm run dev -- --host 127.0.0.1`；默认地址 http://127.0.0.1:5173，端口被占用时以实际输出为准。
- 前端构建：`npm run build`。
- 后端运行：`npm run backend:dev`；构建：`npm run backend:build`。需要 Java 17+ 和 Maven，运行还需要 MySQL。
- 本机 Maven 缓存若需留在 E 盘，在 backend 目录运行：`mvn '-Dmaven.repo.local=E:/vue3-project/.m2-repository' package`。PowerShell 中须引用完整 -D 参数。
- 当前没有配置 npm test/lint 脚本，仓库也未发现后端测试目录。构建通过不代表端到端联调通过。

## 重要约定
- 前端入口 `src/main.js`；页面 `src/views`；Pinia `src/stores`；API `src/services`；环境配置 `src/config/env.js`。
- `VITE_USE_MOCK_API=true` 只调用浏览器内的 mock；false 才调用后端。切换环境变量后重启 Vite，已登录的浏览器可能需要退出后重新登录。
- 真实请求通过统一 axios 客户端携带 Bearer Token 与 X-Tenant-ID。API 改动要同时检查服务层、DTO、Controller 和 mock 的对应实现。
- 后端代码根目录 `backend/src/main/java/com/tenantflow`，配置在 `backend/src/main/resources`。
- 不将 .env、真实凭据、node_modules、构建产物、缓存写入知识文档或提交到版本库。
- 这是开发骨架，不能把示例 SSO、租户筛选或 mock 状态当成已完成的生产认证、租户授权或健康检查。

## 维护项目记忆
- 修改结构、接口、配置或启动方式时，同步更新 `docs/项目架构.md`。
- 完成实质改动后更新 `docs/开发记录.md`：日期、改动、验证结果、待办和未验证项；不记录秘密。
- 摘要保持精简，通过文件路径指向实现；不复制整份源码，不声称永久记住或已验证未执行的流程。

## SSO 学习模式
- 先读 sso-lab/README.md；启动/停止脚本为 sso-lab/start.ps1、stop.ps1。
- A 使用 npm run sso:a，B 使用 npm run sso:b。Keycloak 9090，A/B 后端 8080/8081，sso profile 使用各自 H2 文件。
- 新 OIDC 认证与旧演示模式通过 tenantflow.sso.enabled 隔离；改认证后运行 python sso-lab/verify-sso.py，验证签名、客户端隔离、PKCE 和跨系统免登录。
- 不把认证中心退出描述成实时吊销所有 JWT。令牌保存在内存，不写入日志或文档。
