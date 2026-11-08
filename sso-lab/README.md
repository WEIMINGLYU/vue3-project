# 本地真实 SSO 学习实验

## 五个进程，三个逻辑系统

| 系统 | 地址 | 代码和数据 |
| --- | --- | --- |
| 统一认证中心 Keycloak 26.8.2 | http://127.0.0.1:9090 | runtime/keycloak-26.8.2；sso-learning realm |
| 业务 A 前端 | http://127.0.0.1:5173 | 原 Vue 项目，.env.sso |
| 业务 A 后端 | http://127.0.0.1:8080/api | Spring Boot，backend/data/sso-a |
| 业务 B 前端 | http://127.0.0.1:5174 | sso-lab/app-b 独立审阅工作台 |
| 业务 B 后端 | http://127.0.0.1:8081/api | 复用 Spring Boot 源码的独立进程，backend/data/sso-b |

A/B 共享后端实现但不共享业务数据库、客户端或访问令牌。两个前端有不同界面、不同 origin。认证使用真实 Keycloak OIDC 授权码 + PKCE S256，后端校验 JWT 签名、issuer、时效、audience、azp。这里没有使用 mock 数据或演示换票。

为避免依赖你的 MySQL 账号并隔离学习数据，SSO profile 使用各自的本地 H2 文件数据库；默认 MySQL profile 仍保留。后端将认证中心已验证邮箱匹配到预置本地账号，生产应建立 issuer + subject 的持久绑定。其他既有业务骨架限制见项目架构。

## 亲自验证

请统一使用 127.0.0.1，不要混用 localhost。使用同一浏览器配置打开 A/B；无痕窗口相当于一个尚未登录的新浏览器。

1. 若当前已登录，先在 B 点击“退出统一认证中心”，再访问 A。
2. 打开 A，地址会跳到 9090 的 Keycloak 登录页面。
3. 学习账号：alex.chen@example.com；密码：LearnSSO-2026!。这是本地预置实验账号，不是用户真实密码。SSO 模式不使用旧的 admin123 本地密码登录。
4. 登录后回到 A，显示用户和后端真实订单。
5. 从 A 打开 B，经过认证中心后直接显示 B 页面，无需再次输入密码。
6. B 点击“仅退出 B”：身份和订单隐藏，显示“系统 B 已退出”。刷新、关闭标签页后重新打开仍保持退出；点击“重新进入 B”才再次登录，通常无需密码，因为认证中心会话没有退出。
7. B 点击“退出统一认证中心”，再重新进入：需要输入密码。
8. 用无痕窗口访问 A/B：需要重新登录，因为没有原浏览器的认证中心 Cookie。

中心 Cookie 只发给认证中心，A/B 的访问令牌在各自页面内存中。正常登录状态刷新页面会重新经过认证中心确认登录；B 主动本地退出后会在该浏览器的 localStorage 记录退出标记（不含令牌），刷新或关闭页面重开不会立即自动登录；同一浏览器其他已打开的 B 页面会同步退出。浏览器 DevTools Network 中可以查看 auth 跳转（带 code_challenge）、code 回调、token 换票和 Bearer API 请求。不要复制完整令牌到聊天或日志。

退出认证中心会结束 SSO 会话、阻止后续刷新；另一个已经打开的系统可能在其现有访问令牌过期前继续调用 API（本实验 5 分钟）。这不等于实时吊销所有 JWT。A 的退出按钮执行认证中心退出。

## 重启与停止

已安装运行时在 sso-lab/runtime 内，Keycloak 使用独立下载的 Temurin JDK 25（SHA256 已核验），没有修改系统 Java。下载来源和校验值在 runtime/downloads.json；Keycloak ZIP SHA1 已与官方文件核对。不要提交运行时、数据库、日志或 Token。

项目根目录 PowerShell：

```powershell
.\sso-lab\start.ps1
.\sso-lab\stop.ps1
```

start.ps1 只在所有端口空闲时启动；不会杀死占用端口的其他程序。stop.ps1 仅停止它记录的进程树并核对进程创建时间。若从终端手动启动，使用各自终端的 Ctrl+C 停止。

单独启动一个服务（在五个终端分别执行）：

```powershell
.\sso-lab\run-service.ps1 keycloak
.\sso-lab\run-service.ps1 backend-a
.\sso-lab\run-service.ps1 backend-b
.\sso-lab\run-service.ps1 frontend-a
.\sso-lab\run-service.ps1 frontend-b
```

后端依赖 JDK 17+（本机使用 JAVA_HOME 指向的 JDK 20）。首次源代码构建：npm install --legacy-peer-deps；后端在 backend 下使用 mvn '-Dmaven.repo.local=E:/vue3-project/.m2-repository' package。认证中心初次构建启动可能需要约一分钟。

Keycloak 使用 start-dev，所有服务只监听回环地址，用于本机学习，未做生产部署。未创建管理员账号；导入文件负责建立学习 realm 和两个客户端。已存在 realm 在启动时会跳过导入，修改导入文件不会自动改变现有 realm。

## 验证脚本

启动五个服务后执行：

```powershell
python .\sso-lab\verify-sso.py
```

只用 Python 标准库。测试第一次密码登录、第二个客户端免密、两个后端访问、无 Token 拒绝、跨系统 Token 拒绝、JWT 篡改拒绝、演示换票不可绕过、code 不可重放、PKCE 错误拒绝、无 Cookie 需要登录、退出后需要登录。测试会创建和退出自己的独立认证会话，不使用你的浏览器 Cookie，不输出完整 Token。

测试的 Cookie 策略适配本机 HTTP 回环安全上下文；所有地址固定为 127.0.0.1，不要照搬到远程 HTTP 环境。

## 官方资料

- https://www.keycloak.org/getting-started/getting-started-zip
- https://www.keycloak.org/securing-apps/javascript-adapter
- https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html

## 系统 A 用户管理

系统 A 新增 /users 页面，仅管理员可见，支持用户列表、新增账号、角色及租户分配、允许访问 B。当前代码和模拟测试已完成；认证中心的后台服务账号初始化仍待用户明确授权，新增账号尚不能真实执行。不要把此阶段描述成真实开户联调完成。

后端配置由 run-service.ps1 从 runtime/user-management.properties 读取。服务凭据只用于 sso-learning realm 的用户管理，不放入 VITE_* 或浏览器。setup-user-management.py 是待批准后的配置脚本，具体范围与状态见 docs/项目架构.md。

登录主题源码：sso-lab/themes/tenantflow。修改主题无需更改前端登录表单；认证仍由 Keycloak 负责。
