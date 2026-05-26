# vue3-project

一个基于 Vue 3 + Vite + Spring Boot 的企业后台骨架，已经预置以下能力：

- 对接 Spring Boot API 的统一 `axios` 客户端
- SSO 单点登录回调与换票流程
- SaaS 多租户上下文与租户切换
- 业务一览页、分页筛选、Excel/PDF 导出
- 用户、角色、权限基础表与管理接口
- 系统状态页、错误日志、报警事件、Actuator 健康检查
- MySQL、Redis、Nginx、Docker Compose 商业化拓扑
- 本地 `mock` 模式，便于前后端未联调前先验收页面

## 启动

后端：

```sh
npm run backend:dev
```

前端：

```sh
npm install
npm run dev
```

## 环境变量

复制 `.env.example` 后按你的 Spring Boot 实际接口修改：

```sh
cp .env.example .env
```

Windows PowerShell 也可以直接新建：

```powershell
Copy-Item .env.example .env
```

## Spring Boot 对接约定

前端默认会调用这些接口：

- `GET /auth/me`：获取当前登录用户、角色、可访问租户
- `POST /auth/sso/exchange`：将 SSO `code` 换成业务令牌
- `GET /reports/orders`：获取业务一览分页数据

请求头约定：

- `Authorization: Bearer <accessToken>`
- `X-Tenant-ID: <tenantId>`

### `POST /auth/sso/exchange` 返回建议

```json
{
  "accessToken": "jwt-token",
  "refreshToken": "refresh-token",
  "expiresAt": 1770000000000,
  "tenantId": "tenant-a",
  "user": {
    "id": "u-1001",
    "name": "Alex Chen",
    "email": "alex@example.com",
    "roles": ["ADMIN", "ANALYST"],
    "tenants": [
      { "id": "tenant-a", "name": "华东事业部" },
      { "id": "tenant-b", "name": "海外渠道中心" }
    ]
  }
}
```

### `GET /reports/orders` 返回建议

```json
{
  "records": [
    {
      "id": "tenant-a-1",
      "orderNo": "SO-202604-001",
      "customerName": "宁波卓越贸易",
      "status": "ACTIVE",
      "statusLabel": "已完成",
      "amount": 14800.5,
      "updatedAt": "2026-04-27T10:10:00.000Z",
      "tenantId": "tenant-a",
      "tenantName": "华东事业部"
    }
  ],
  "total": 1,
  "page": 1,
  "pageSize": 10
}
```

## 目录说明

- `src/services`：HTTP 与后端接口封装
- `src/stores`：认证、租户、业务数据状态
- `src/views`：登录、回调、业务一览页面
- `src/utils/export.js`：Excel/PDF 导出

## Mock 模式

`.env.example` 默认连接真实 Spring Boot：`VITE_USE_MOCK_API=false`。如果只想看纯前端演示，可以改成 `true`。

## 运维与商业化部署

本项目新增了 `backend/` 和 `infra/`：

- `backend/`：Spring Boot API、权限模型、动态业务数据、系统状态、日志和报警。
- `infra/nginx.conf`：前端静态资源和 `/api` 反向代理。
- `docker-compose.yml`：Redis、Backend、Nginx 一键编排；数据库连接你电脑本机 MySQL。

完整 Docker 启动：

```sh
npm run build
npm run backend:build
docker compose up --build
```
