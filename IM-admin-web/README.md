# ZChat 管理后台 (Vue)

一个轻量的 ZChat 后台管理前端，已对接真实后端接口，包含：

- 首页统计看板（在线人数、峰值、消息量、新增用户）
- 在线人数趋势图
- 在线来源占比
- 用户管理（查询、封禁、解封、设置/取消管理员、查看详情）

## 前置条件

- 后端已启动（默认 `http://localhost:8188`）
- 数据库已执行 `IM-server/db/008_init_admin.sql`
- 至少一个 `im_user` 用户已在 `im_admin` 表中启用

## 启动方式

```bash
cd zchat-admin-web
npm install
npm run dev
```

默认端口 `5174`。

## 接口说明

- 登录：`POST /admin/auth/login`
- 看板：`GET /admin/dashboard`
- 用户列表：`GET /admin/users?keyword=`
- 用户状态：`PUT /admin/users/{userId}/status`
- 管理员设置：`PUT /admin/users/{userId}/admin`
