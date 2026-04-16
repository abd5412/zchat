# ZChat

统一的即时通讯项目仓库，包含后端服务、Web 客户端、管理端和 Flutter 客户端原型。

## 项目结构

```text
zchat/
├── IM-server/        # Spring Boot + Netty 后端
├── zchat-web/           # Vue 3 用户端
├── zchat-admin-web/     # Vue 3 管理端（真实接口）
├── zchat/        # Flutter 客户端原型
└── README.md
```

## 当前实现概览（基于现有代码）

### 后端 `IM-server`
- 认证：邮箱验证码、注册、登录、找回密码
- 令牌：Bearer Token + Redis 校验，支持同账号顶号（旧 token 失效）
- 管理员体系：`im_admin` 管理员表（关联 `im_user`）
- 双 token 体系：用户端 token 与管理端 token 分离，互不挤下线
- 实时通信：Netty WebSocket，支持登录/聊天/心跳/已读回执
- 会话：会话列表、置顶、免打扰、清空未读、删除会话
- 好友：搜索用户、好友申请、处理申请、好友列表、备注、删除
- 群组：建群、成员管理、管理员设置、转让群主、退群、解散
- 用户资料：查询/更新 `users/me`
- 验证码防刷：IP/邮箱/全局三层限流（Redis 计数）

### Web 用户端 `zchat-web`
- 页面：`/login`、`/dashboard`、`/friends`、`/groups`、`/profile`
- 技术：Vue 3 + Vite + Pinia + Element Plus
- API 代理：通过 Vite `server.proxy` 转发到后端
- WebSocket：连接 `ws://localhost:8089/ws`

### 管理端 `zchat-admin-web`
- 页面：运营看板、用户管理
- 数据源：后端 `/admin/**` 真实接口

### Flutter 客户端原型 `zchat`
- 已包含登录态持久化、HTTP 请求封装、WebSocket 通道能力
- 默认后端地址：`http://localhost:8188`

## 技术栈

- 后端：Java 8、Spring Boot 2.7.18、Netty 4.1.70、PostgreSQL、Redis
- 用户端：Vue 3.5、Vite 7、Pinia、Element Plus
- 管理端：Vue 3.5、Vite 7
- 移动端：Flutter (Dart 3)

## 快速启动

## 1) 环境要求

- Java 8+
- Maven 3.6+
- Node.js `^20.19.0 || >=22.12.0`
- PostgreSQL 12+
- Redis 5+
- Flutter 3.x（仅 Flutter 客户端需要）

## 2) 初始化数据库

按顺序执行：

```bash
cd IM-server/db
psql -U <user> -d <db_name> -f 001_init_im_user.sql
psql -U <user> -d <db_name> -f 002_init_friend_group.sql
psql -U <user> -d <db_name> -f 003_init_conversation.sql
psql -U <user> -d <db_name> -f 004_init_message.sql
psql -U <user> -d <db_name> -f 005_init_verification_code.sql
psql -U <user> -d <db_name> -f 006_init_message_status.sql
psql -U <user> -d <db_name> -f 007_init_user_token.sql
psql -U <user> -d <db_name> -f 008_init_admin.sql
psql -U <user> -d <db_name> -f 009_init_release_package.sql
```

初始化管理员（示例）：
```sql
INSERT INTO im_admin(user_id, role, status) VALUES (<已有用户ID>, 2, 1)
ON CONFLICT (user_id) DO UPDATE SET role = EXCLUDED.role, status = EXCLUDED.status, updated_at = CURRENT_TIMESTAMP;
```

## 3) 启动后端

```bash
cd IM-server
mvn spring-boot:run
```

默认端口：
- HTTP API: `http://localhost:8188`
- TCP: `8088`
- WebSocket: `ws://localhost:8089/ws`

## 4) 启动 Web 用户端

```bash
cd zchat-web
npm install
npm run dev
```

常用命令：
- `npm run dev:test`
- `npm run dev:staging`
- `npm run build`
- `npm run build:mobile`
- `npm run preview`

## 5) 启动管理端

```bash
cd zchat-admin-web
npm install
npm run dev
```

管理端登录接口：`POST /admin/auth/login`（使用已被设为管理员的用户邮箱和密码）

## 6) 启动 Flutter 客户端（可选）

```bash
cd zchat
flutter pub get
flutter run
```

## 后端 API 一览

### 认证
- `POST /auth/send-code`
- `POST /auth/register`
- `POST /auth/login`
- `POST /auth/forgot-password`

### 用户
- `GET /users/me`
- `PUT /users/me`

### 消息
- `GET /messages`
- `POST /messages`
- `PUT /messages/{targetId}/read`
- `POST /messages/read-receipt`

### 会话
- `GET /conversations`
- `POST /conversations`
- `PUT /conversations/{targetId}/read`
- `PUT /conversations/{targetId}/pin`
- `PUT /conversations/{targetId}/mute`
- `DELETE /conversations/{targetId}`

### 好友
- `GET /friends`
- `GET /friends/search`
- `POST /friends/requests`
- `GET /friends/requests/received`
- `GET /friends/requests/sent`
- `PUT /friends/requests/{requestId}`
- `DELETE /friends/{friendId}`
- `PUT /friends/{friendId}/remark`

### 群组
- `POST /groups`
- `GET /groups`
- `GET /groups/{groupId}`
- `GET /groups/{groupId}/members`
- `POST /groups/{groupId}/members`
- `DELETE /groups/{groupId}/members/{userId}`
- `DELETE /groups/{groupId}/quit`
- `DELETE /groups/{groupId}`
- `PUT /groups/{groupId}`
- `PUT /groups/{groupId}/members/{userId}/admin`
- `PUT /groups/{groupId}/transfer`

### 管理后台
- `POST /admin/auth/login`
- `GET /admin/me`
- `GET /admin/dashboard`
- `GET /admin/users?keyword=`
- `PUT /admin/users/{userId}/status`
- `PUT /admin/users/{userId}/admin`

## WebSocket 消息类型

- `1` LOGIN
- `2` LOGOUT
- `3` CHAT
- `4` STATUS_CHANGE
- `5` ERROR
- `6` HEARTBEAT
- `7` READ_RECEIPT

## 配置说明

- 后端核心配置：`IM-server/src/main/resources/application.yml`
- 前端环境变量：`zchat-web/.env.*`
- Vite 代理目标优先级：`BACKEND_URL` > `VITE_BACKEND_URL` > 默认值

## 已知限制与待完善

- 管理员体系需先初始化至少一个管理员账号（见 `IM-server/db/008_init_admin.sql`）
- 自动化测试（单元/集成/E2E）尚未完善
- 生产安全与运维能力（HTTPS、监控告警、CI/CD）需进一步补全

## 文档说明

历史根目录文档已合并到本 README，后续以本文件为唯一项目总文档入口。
