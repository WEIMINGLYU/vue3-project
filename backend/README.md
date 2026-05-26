# TenantFlow Backend

Spring Boot 后端骨架，目标是给当前 Vue 控制台提供真实动态数据和商业系统基础设施。

## 已包含能力

- SSO 换票接口：`POST /api/auth/sso/exchange`
- 当前用户接口：`GET /api/auth/me`
- 业务订单分页：`GET /api/reports/orders`
- 用户、角色、权限列表：`GET /api/admin/users|roles|permissions`
- 系统状态页接口：`GET /api/ops/status`
- 测试报警接口：`POST /api/ops/alerts/test`
- MySQL 表结构自动维护和演示数据初始化
- Spring Security Bearer Token
- Redis 会话缓存，Redis 不可用时本地开发会降级到内存会话
- Actuator 健康检查、日志文件、错误入库和报警事件

## 本地启动

```sh
cd backend
mvn spring-boot:run
```

默认连接你本机 MySQL：`localhost:3306/tenantflow`。

可用环境变量覆盖：

```powershell
$env:TENANTFLOW_DB_URL="jdbc:mysql://localhost:3306/tenantflow?createDatabaseIfNotExist=true&useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Tokyo"
$env:TENANTFLOW_DB_USERNAME="root"
$env:TENANTFLOW_DB_PASSWORD="你的MySQL密码"
```

前端 `.env` 需要关闭 mock：

```env
VITE_USE_MOCK_API=false
VITE_API_BASE_URL=/api
VITE_API_PROXY_TARGET=http://localhost:8080
```

## Docker 商业化拓扑

根目录执行：

```sh
npm run build
cd backend && mvn package
cd ..
docker compose up --build
```

服务：

- Nginx + 前端：`http://localhost:8088`
- Backend API：`http://localhost:8080/api`
- MySQL：使用你电脑本机 `localhost:3306`
- Redis：`localhost:6379`

生产环境需要补齐 HTTPS、真实 SSO Provider、密码/密钥管理、对象存储、日志采集、APM 和正式告警 Webhook。
