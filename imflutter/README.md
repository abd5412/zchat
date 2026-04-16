# ZChat Flutter 客户端

基于 Flutter 的移动端/多端 ZChat 客户端，实现了与 `IM-server` 后端的接口兼容，支持认证、会话、消息、好友、群组、个人资料等核心能力，并针对移动端（尤其 iOS）做了交互与 UI 优化。

## 1. 项目功能

### 1.1 认证模块
- 邮箱验证码发送
- 登录（邮箱 + 密码 + 验证码）
- 注册（邮箱 + 昵称 + 手机 + 密码 + 验证码）
- 忘记密码（邮箱 + 验证码 + 新密码）
- 登录态持久化（本地保存 token 和 user）

### 1.2 聊天与会话
- 会话列表加载与显示
- 会话未读数显示
- 消息发送（HTTP 持久化 + WebSocket 实时推送）
- 消息已读回执
- 聊天页头像显示：
  - 对方头像在消息气泡前
  - 自己头像在消息气泡后
- 聊天页分页加载优化：
  - 首屏默认仅加载最近一页
  - 上滑到顶部按页加载更早历史消息

### 1.3 好友模块
- 搜索用户
- 发送好友申请
- 查看收到/发出的申请
- 同意/拒绝好友申请
- 好友备注修改
- 删除好友
- 从好友列表直接发起私聊

### 1.4 群组模块
- 创建群组
- 查看群组列表
- 查看群详情与成员
- 邀请成员入群
- 更新群信息
- 退出群组 / 解散群组
- 从群组列表直接发起群聊

### 1.5 个人资料与 UI 设置
- 查看并更新个人资料（昵称、手机号、头像 URL）
- 头像形状设置（默认圆角矩形，可切换圆形）
- 设置本地持久化，重启后保留

---

## 2. 技术栈与依赖

- Flutter SDK: `3.x`
- Dart SDK: `^3.11.4`
- HTTP 请求: `http`
- 本地持久化: `shared_preferences`
- 实时通信: `web_socket_channel`

`pubspec.yaml` 关键依赖：
- `http`
- `shared_preferences`
- `web_socket_channel`
- `cupertino_icons`

---

## 3. 后端接口兼容说明

当前客户端按以下服务地址接入：

- HTTP API 默认：`http://localhost:8188`
- WebSocket 默认：`ws://localhost:8089/ws`

支持通过 `--dart-define` 覆盖：
- `API_BASE_URL`
- `API_PREFIX`（新增：统一后端接口前缀）
- `WS_URL`（可选：显式指定 WebSocket 地址）
- `WS_PATH`（可选：仅在 Web 且未设置 `WS_URL` 时生效，默认 `/api/ws`）

示例：

```bash
flutter run \
  --dart-define=API_BASE_URL=http://192.168.1.100:8188 \
  --dart-define=API_PREFIX= \
  --dart-define=WS_URL=ws://192.168.1.100:8089/ws
```

Web 场景推荐（同域代理）：

```bash
flutter run -d chrome \
  --dart-define=API_BASE_URL= \
  --dart-define=API_PREFIX=/api
```

注意：
- iOS/Android 真机调试时，不能使用 `localhost` 指向电脑服务。
- 请改为电脑局域网 IP，并确保端口可访问。
- `API_PREFIX` 建议只配置前缀路径，如 `/api`，不要带协议和域名。
- Web 端如果不传 `WS_URL`，会自动使用当前页面域名拼接：
  - `https://域名` -> `wss://域名/api/ws`
  - `http://域名` -> `ws://域名/api/ws`

### 3.1 macOS 全量打包（推荐）

为避免增量构建缓存导致结果不一致，macOS 打包建议固定使用全量流程：

```bash
./scripts/build_macos_full.sh
```

脚本会自动执行：
- `flutter clean`
- `flutter pub get`
- `flutter build macos --release`

默认使用：
- `API_BASE_URL=https://im.catincar.xyz`
- `API_PREFIX=/api`
- `WS_URL=wss://im.catincar.xyz/api/ws`

可通过环境变量覆盖，例如：

```bash
API_BASE_URL=https://example.com \
API_PREFIX=/api \
WS_URL=wss://example.com/api/ws \
./scripts/build_macos_full.sh
```

如需打包前清空本机登录缓存（SharedPreferences）：

```bash
RESET_APP_DATA=1 ./scripts/build_macos_full.sh
```

### 3.2 Windows 全量打包（推荐）

Windows 端打包同样建议固定使用全量流程：

```bash
./scripts/build_windows_full.ps1
```

涔熷彲浠ュ湪 Windows 鍛戒护琛屼笅鐩存帴浣跨敤锛?

```bat
scripts\build_windows_full.bat
```

脚本会自动执行：
- `flutter clean`
- `flutter pub get`
- `flutter build windows --release`

默认使用：
- `API_BASE_URL=https://im.catincar.xyz`
- `API_PREFIX=/api`
- `WS_URL=wss://im.catincar.xyz/api/ws`

可通过环境变量覆盖，例如：

```bash
$env:API_BASE_URL="https://example.com"
$env:API_PREFIX="/api"
$env:WS_URL="wss://example.com/api/ws"
./scripts/build_windows_full.ps1
```

濡傛灉浣跨敤 `.bat`锛屽彲浠ヨ繖鏍疯缃悗鎵ц锛?

```bat
set API_BASE_URL=https://example.com
set API_PREFIX=/api
set WS_URL=wss://example.com/api/ws
scripts\build_windows_full.bat
```

---

## 4. 项目目录说明

```text
zchat/
├── android/                  # Android 工程
├── ios/                      # iOS 工程
├── web/                      # Web 工程
├── linux/                    # Linux 工程
├── macos/                    # macOS 工程
├── windows/                  # Windows 工程
├── lib/
│   └── main.dart             # 当前核心业务实现（页面、状态、API、WS）
├── test/
│   └── widget_test.dart      # 基础渲染测试
├── pubspec.yaml              # 依赖与版本配置
├── analysis_options.yaml     # Dart/Flutter lint 配置
└── README.md                 # 当前文档
```

说明：
- 当前版本将业务代码集中在 `lib/main.dart`，便于快速联调。
- 后续可按 `pages/`, `services/`, `models/`, `widgets/` 进行模块化拆分。

---

## 5. 本地开发与运行

### 5.1 环境准备
1. 安装 Flutter SDK（建议稳定版）
2. 执行环境检查：

```bash
flutter doctor
```

3. 安装依赖：

```bash
cd zchat
flutter pub get
```

### 5.2 启动调试

#### iOS 模拟器
```bash
flutter run -d ios
```

#### Android 模拟器/设备
```bash
flutter run -d android
```

#### Web（Chrome）
```bash
flutter run -d chrome
```

如果浏览器调试遇到 CORS，请确保后端已对 `OPTIONS` 预检放行并已重启。

### 5.3 质量检查

```bash
flutter analyze
flutter test
```

---

## 6. 打包与发布

### 6.1 Android 打包

### 生成 APK（测试分发）
```bash
flutter build apk --release
```

产物：
- `build/app/outputs/flutter-apk/app-release.apk`

### 生成 AAB（应用商店推荐）
```bash
flutter build appbundle --release
```

产物：
- `build/app/outputs/bundle/release/app-release.aab`

发布前建议：
- 配置签名（`android/key.properties` + `build.gradle`）
- 校验版本号（`pubspec.yaml` 的 `version`）
- 执行 `flutter analyze` / `flutter test`

### 6.2 iOS 打包

### CLI 构建（不签名）
```bash
flutter build ios --release --no-codesign
```

### Xcode Archive（推荐发布流程）
1. 打开 `ios/Runner.xcworkspace`
2. 选择 `Any iOS Device (arm64)`
3. Product -> Archive
4. 在 Organizer 中上传 App Store Connect 或导出 IPA

发布前建议：
- 配置 Bundle Identifier
- 配置签名证书与 Provisioning Profile
- 校验 `Info.plist` 权限描述
- 真机回归测试网络与 WebSocket

### 6.3 Web 打包

#### 线上标准打包命令（推荐）

```bash
flutter build web --release \
  --dart-define=API_BASE_URL= \
  --dart-define=API_PREFIX=/api
```

产物目录：
- `build/web/`

说明：
- `API_BASE_URL=` 为空时，请求将走当前站点域名（同域）。
- `API_PREFIX=/api` 会让所有 HTTP 接口变为 `/api/**`，便于 Nginx 将页面请求和后端请求分流。
- Web 端默认自动生成 WS 地址（推荐）：
  - `https` 页面自动走 `wss://当前域名/api/ws`
  - `http` 页面自动走 `ws://当前域名/api/ws`
- 若需要自定义 WS 路径，可加 `--dart-define=WS_PATH=/custom/ws`。
- 若需要接入独立 ZChat 域名，再显式传 `--dart-define=WS_URL=...`。

#### 非根路径部署（可选）

如果项目部署在二级目录（如 `https://im.example.com/im/`），需要加 `--base-href`：

```bash
flutter build web --release \
  --base-href /im/ \
  --dart-define=API_BASE_URL= \
  --dart-define=API_PREFIX=/api
```

#### Nginx 参考配置（同域代理）

```nginx
server {
  listen 80;
  server_name im.example.com;

  root /data/www/zchat-web;
  index index.html;

  # Flutter Web 静态资源 + SPA 路由回退
  location / {
    try_files $uri $uri/ /index.html;
  }

  # HTTP API：统一走 /api 前缀
  location /api/ {
    proxy_pass http://127.0.0.1:8188/;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
  }

  # WebSocket：对外 /api/ws，转发到后端 /ws
  location = /api/ws {
    proxy_pass http://127.0.0.1:8089/ws;
    proxy_http_version 1.1;
    proxy_set_header Upgrade $http_upgrade;
    proxy_set_header Connection "upgrade";
    proxy_set_header Host $host;
  }
}
```

#### 线上发布流程（建议）
1. 在发布机执行 `flutter clean && flutter pub get`。
2. 用上面的线上命令执行 `flutter build web --release`。
3. 将 `build/web/` 全量同步到 Nginx 静态目录（如 `/data/www/zchat-web`）。
4. 执行 `nginx -t` 检查配置后 reload。
5. 打开线上域名，验证：
   - 页面能正常刷新且不会 404（`try_files` 生效）
   - 所有 HTTP 接口均为 `/api/**`
   - WebSocket 能正常握手（101）
   - 登录、会话、收发消息全链路正常

#### 注意事项（高频问题）
- 不要把 `API_PREFIX` 写成 `api`（缺少 `/`），建议固定写 `/api`。
- 如果你手动指定 `WS_URL`，且站点是 HTTPS，必须使用 `wss://`，否则浏览器会拦截混合内容。
- 代理 WebSocket 时必须包含 `Upgrade/Connection` 头，否则连接会失败。
- 若后端有 CORS 配置，同域代理模式下通常可简化；跨域模式需单独放开 Origin。
- 修改 `--base-href` 后，Nginx 的 `location` 与部署目录要保持一致。

---

## 7. 运行参数与环境配置

常用启动参数：

```bash
flutter run \
  --dart-define=API_BASE_URL=http://<server-ip>:8188 \
  --dart-define=API_PREFIX= \
  --dart-define=WS_URL=ws://<server-ip>:8089/ws
```

Web 线上参数（同域 + `/api` 前缀，WS 自动同域）：

```bash
flutter build web --release \
  --dart-define=API_BASE_URL= \
  --dart-define=API_PREFIX=/api
```

推荐区分环境：
- 开发：本地或测试服务器
- 预发：预发布后端
- 生产：正式域名与 HTTPS/WSS

---

## 8. 常见问题

### 8.1 `ClientException: connection closed while receiving data`
通常是 HTTP 连接生命周期处理不当或网络中断。当前客户端已修复连接关闭时机；若仍出现请检查后端稳定性和代理配置。

### 8.2 Web 调试 CORS 报错
确认后端：
- CORS 配置允许前端 Origin
- `OPTIONS` 预检请求已放行
- 服务已重启

如果使用同域 Nginx 代理（推荐）：
- 前端请求走 `/api/**`
- 前后端同域，通常无需额外 CORS 放开

### 8.3 真机连接不到后端
- 不要用 `localhost`
- 改为电脑局域网 IP
- 确保防火墙允许 8188/8089
- 确保手机与电脑在同一网络

### 8.4 消息重复显示
已在客户端通过 `messageId` 去重与合并更新处理。若异常复现，请带日志定位消息流（HTTP 返回 + WebSocket 推送）是否重复。

---

## 9. 后续优化建议

- 代码模块化拆分（从 `main.dart` 拆到 `services/pages/widgets`）
- 引入状态管理（Riverpod / Bloc）
- 聊天消息虚拟列表与长会话性能优化
- 图片/文件消息与上传能力
- 消息撤回、转发、引用回复
- 完整离线缓存策略

---

## 10. 维护说明

- 版本号：在 `pubspec.yaml` 的 `version` 维护
- 新增接口：优先在 `ImApi` 内统一封装
- 新增本地设置：统一通过 `SessionStore` 持久化
- 提交前建议执行：

```bash
dart format .
flutter analyze
flutter test
```
