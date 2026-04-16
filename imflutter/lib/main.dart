import 'dart:async';
import 'dart:convert';
import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:flutter/cupertino.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';
import 'package:web_socket_channel/web_socket_channel.dart';

const String kApiBaseUrl = String.fromEnvironment(
  'API_BASE_URL',
  defaultValue: 'http://localhost:8188',
);
const String kApiPrefix = String.fromEnvironment(
  'API_PREFIX',
  defaultValue: '',
);
const String kWsUrl = String.fromEnvironment('WS_URL', defaultValue: '');
const String kWsPath = String.fromEnvironment(
  'WS_PATH',
  defaultValue: '/api/ws',
);

class DesktopShellBridge {
  static const MethodChannel _channel = MethodChannel('im.desktop.shell');

  static bool get _enabled => !kIsWeb && Platform.isMacOS;

  static Future<void> setLoginState(bool loggedIn) async {
    if (!_enabled) return;
    try {
      await _channel.invokeMethod('setLoginState', {'loggedIn': loggedIn});
    } catch (_) {}
  }

  static Future<void> setUnreadCount(int count) async {
    if (!_enabled) return;
    try {
      await _channel.invokeMethod('setUnreadCount', {'count': count});
    } catch (_) {}
  }
}

String initialOf(String? text, {String fallback = '?'}) {
  final value = (text ?? '').trim();
  if (value.isEmpty) return fallback;
  return value.substring(0, 1);
}

Widget buildAvatar({
  required String? imageUrl,
  required String fallbackText,
  required bool isCircle,
  double size = 32,
  Color backgroundColor = const Color(0xFFDDF3F2),
  TextStyle textStyle = const TextStyle(fontWeight: FontWeight.w700),
}) {
  final safeUrl = (imageUrl ?? '').trim();
  final hasImage = safeUrl.isNotEmpty;
  final radius = BorderRadius.circular(10);

  Widget content;
  if (hasImage) {
    content = Image.network(
      safeUrl,
      fit: BoxFit.cover,
      width: size,
      height: size,
      errorBuilder: (context, error, stackTrace) =>
          Center(child: Text(initialOf(fallbackText), style: textStyle)),
    );
  } else {
    content = Center(child: Text(initialOf(fallbackText), style: textStyle));
  }

  final box = Container(
    width: size,
    height: size,
    color: backgroundColor,
    child: content,
  );

  if (isCircle) {
    return ClipOval(child: box);
  }
  return ClipRRect(borderRadius: radius, child: box);
}

void main() {
  runApp(const ZChatApp());
}

class ZChatApp extends StatefulWidget {
  const ZChatApp({super.key});

  @override
  State<ZChatApp> createState() => _ZChatAppState();
}

class _ZChatAppState extends State<ZChatApp> {
  final SessionStore session = SessionStore();

  @override
  void initState() {
    super.initState();
    session.addListener(_syncDesktopState);
    unawaited(session.init());
  }

  @override
  void dispose() {
    session.removeListener(_syncDesktopState);
    super.dispose();
  }

  void _syncDesktopState() {
    unawaited(DesktopShellBridge.setLoginState(session.isLoggedIn));
    if (!session.isLoggedIn) {
      unawaited(DesktopShellBridge.setUnreadCount(0));
    }
  }

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: session,
      builder: (context, child) {
        return MaterialApp(
          debugShowCheckedModeBanner: false,
          title: 'ZChat Mobile',
          theme: ThemeData(
            useMaterial3: true,
            colorScheme: ColorScheme.fromSeed(
              seedColor: const Color(0xFF0A7F78),
              primary: const Color(0xFF0A7F78),
              secondary: const Color(0xFFF9A825),
              surface: const Color(0xFFF4F7F9),
            ),
            scaffoldBackgroundColor: const Color(0xFFF4F7F9),
            appBarTheme: const AppBarTheme(
              centerTitle: false,
              elevation: 0,
              backgroundColor: Colors.white,
              foregroundColor: Color(0xFF17202A),
            ),
            inputDecorationTheme: const InputDecorationTheme(
              filled: true,
              fillColor: Colors.white,
              border: OutlineInputBorder(
                borderRadius: BorderRadius.all(Radius.circular(14)),
                borderSide: BorderSide(color: Color(0xFFDDE3E8)),
              ),
              enabledBorder: OutlineInputBorder(
                borderRadius: BorderRadius.all(Radius.circular(14)),
                borderSide: BorderSide(color: Color(0xFFDDE3E8)),
              ),
              focusedBorder: OutlineInputBorder(
                borderRadius: BorderRadius.all(Radius.circular(14)),
                borderSide: BorderSide(color: Color(0xFF0A7F78), width: 1.4),
              ),
              contentPadding: EdgeInsets.symmetric(
                horizontal: 14,
                vertical: 12,
              ),
            ),
          ),
          home: session.isReady
              ? (session.isLoggedIn
                    ? HomePage(session: session)
                    : LoginPage(session: session))
              : const SplashPage(),
        );
      },
    );
  }
}

class SplashPage extends StatelessWidget {
  const SplashPage({super.key});

  @override
  Widget build(BuildContext context) {
    return const Scaffold(
      body: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            CupertinoActivityIndicator(radius: 16),
            SizedBox(height: 12),
            Text('正在初始化...'),
          ],
        ),
      ),
    );
  }
}

class SessionStore extends ChangeNotifier {
  static const _tokenKey = 'token';
  static const _userKey = 'user';
  static const _avatarShapeKey = 'avatar_shape';

  String? token;
  Map<String, dynamic>? user;
  String avatarShape = 'rounded';
  bool isReady = false;

  bool get isLoggedIn => token != null && user != null;
  bool get isAvatarCircle => avatarShape == 'circle';

  Future<void> init() async {
    final prefs = await SharedPreferences.getInstance();
    token = prefs.getString(_tokenKey);
    avatarShape = prefs.getString(_avatarShapeKey) ?? 'rounded';
    final userStr = prefs.getString(_userKey);
    if (userStr != null && userStr.isNotEmpty) {
      user = jsonDecode(userStr) as Map<String, dynamic>;
    }
    isReady = true;
    notifyListeners();
  }

  Future<void> saveLogin(String newToken, Map<String, dynamic> newUser) async {
    token = newToken;
    user = newUser;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_tokenKey, newToken);
    await prefs.setString(_userKey, jsonEncode(newUser));
    notifyListeners();
  }

  Future<void> updateUser(Map<String, dynamic> latestUser) async {
    user = latestUser;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_userKey, jsonEncode(latestUser));
    notifyListeners();
  }

  Future<void> updateAvatarShape(String shape) async {
    if (shape != 'circle' && shape != 'rounded') return;
    avatarShape = shape;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_avatarShapeKey, shape);
    notifyListeners();
  }

  Future<void> logout() async {
    token = null;
    user = null;
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_tokenKey);
    await prefs.remove(_userKey);
    notifyListeners();
  }
}

class ApiException implements Exception {
  ApiException(this.message, {this.unauthorized = false});

  final String message;
  final bool unauthorized;

  @override
  String toString() => message;
}

class ImApi {
  ImApi(this.session, {String? baseUrl, String? apiPrefix})
    : _baseUrl = _normalizeBaseUrl(baseUrl ?? kApiBaseUrl),
      _apiPrefix = _normalizeApiPrefix(apiPrefix ?? kApiPrefix);

  final SessionStore session;
  final String _baseUrl;
  final String _apiPrefix;

  static String _normalizeBaseUrl(String rawBaseUrl) {
    final value = rawBaseUrl.trim();
    if (value.isEmpty) return '';
    return value.endsWith('/') ? value.substring(0, value.length - 1) : value;
  }

  static String _normalizeApiPrefix(String rawPrefix) {
    final value = rawPrefix.trim();
    if (value.isEmpty || value == '/') return '';
    final withLeadingSlash = value.startsWith('/') ? value : '/$value';
    return withLeadingSlash.endsWith('/')
        ? withLeadingSlash.substring(0, withLeadingSlash.length - 1)
        : withLeadingSlash;
  }

  String _buildRequestUrl(String path) {
    final normalizedPath = path.startsWith('/') ? path : '/$path';
    return '$_baseUrl$_apiPrefix$normalizedPath';
  }

  static String _clientSource() {
    if (kIsWeb) return 'Web';
    switch (defaultTargetPlatform) {
      case TargetPlatform.android:
        return 'Android';
      case TargetPlatform.iOS:
        return 'iOS';
      case TargetPlatform.linux:
      case TargetPlatform.macOS:
      case TargetPlatform.windows:
      case TargetPlatform.fuchsia:
        return 'Desktop';
    }
  }

  Future<dynamic> request(
    String path, {
    String method = 'GET',
    Map<String, dynamic>? query,
    Map<String, dynamic>? data,
    bool authRequired = true,
  }) async {
    final uri = Uri.parse(_buildRequestUrl(path)).replace(
      queryParameters: query?.map((k, v) => MapEntry(k, v == null ? '' : '$v')),
    );

    if (authRequired && (session.token == null || session.token!.isEmpty)) {
      throw ApiException('请先登录', unauthorized: true);
    }

    final req = http.Request(method, uri)
      ..headers.addAll({
        'Content-Type': 'application/json',
        'X-Client-Source': _clientSource(),
        if (session.token?.isNotEmpty ?? false)
          'Authorization': 'Bearer ${session.token!}',
      })
      ..body = data == null ? '' : jsonEncode(data);

    final client = http.Client();
    try {
      final response = await client
          .send(req)
          .timeout(const Duration(seconds: 12));
      final body = await response.stream.bytesToString();
      final decoded = body.isEmpty ? null : jsonDecode(body);

      if (response.statusCode == 401) {
        throw ApiException('登录状态失效，请重新登录', unauthorized: true);
      }
      if (response.statusCode < 200 || response.statusCode >= 300) {
        final message = decoded is Map<String, dynamic>
            ? (decoded['message']?.toString() ?? '请求失败(${response.statusCode})')
            : '请求失败(${response.statusCode})';
        throw ApiException(message);
      }

      if (decoded is Map<String, dynamic>) {
        for (final key in const [
          'friends',
          'users',
          'requests',
          'members',
          'conversations',
          'groups',
          'group',
        ]) {
          if (decoded.containsKey(key)) return decoded[key];
        }
        return decoded;
      }

      return decoded;
    } finally {
      client.close();
    }
  }

  Future<void> sendCode({required String email, required String scene}) async {
    await request(
      '/auth/send-code',
      method: 'POST',
      data: {'email': email, 'scene': scene},
      authRequired: false,
    );
  }

  Future<Map<String, dynamic>> login({
    required String email,
    required String password,
    required String code,
  }) async {
    final result = await request(
      '/auth/login',
      method: 'POST',
      data: {'email': email, 'password': password, 'code': code},
      authRequired: false,
    );
    return (result as Map).cast<String, dynamic>();
  }

  Future<void> register({
    required String email,
    required String displayName,
    required String phone,
    required String password,
    required String code,
  }) async {
    await request(
      '/auth/register',
      method: 'POST',
      data: {
        'email': email,
        'displayName': displayName,
        'phone': phone,
        'password': password,
        'code': code,
      },
      authRequired: false,
    );
  }

  Future<void> forgotPassword({
    required String email,
    required String password,
    required String code,
  }) async {
    await request(
      '/auth/forgot-password',
      method: 'POST',
      data: {'email': email, 'password': password, 'code': code},
      authRequired: false,
    );
  }

  Future<void> logout() async {
    await request('/auth/logout', method: 'POST');
  }

  Future<List<Map<String, dynamic>>> getConversations() async {
    final list = (await request('/conversations')) as List<dynamic>;
    return list.cast<Map>().map((e) => e.cast<String, dynamic>()).toList();
  }

  Future<Map<String, dynamic>> createConversation({
    required int targetId,
    required int type,
  }) async {
    final result = await request(
      '/conversations',
      method: 'POST',
      data: {'targetId': targetId, 'type': type},
    );
    return (result as Map).cast<String, dynamic>();
  }

  Future<List<Map<String, dynamic>>> getMessages({
    required int targetId,
    required int type,
    int limit = 50,
    int offset = 0,
  }) async {
    final list = await request(
      '/messages',
      query: {
        'targetId': targetId,
        'type': type,
        'limit': limit,
        'offset': offset,
      },
    );
    return (list as List<dynamic>)
        .cast<Map>()
        .map((e) => e.cast<String, dynamic>())
        .toList();
  }

  Future<int> sendMessage({
    required int receiverId,
    required int type,
    required String content,
  }) async {
    final result = await request(
      '/messages',
      method: 'POST',
      data: {'receiverId': receiverId, 'type': type, 'content': content},
    );
    return int.parse('${(result as Map<String, dynamic>)['messageId']}');
  }

  Future<void> clearUnread({required int targetId, required int type}) async {
    await request(
      '/conversations/$targetId/read',
      method: 'PUT',
      query: {'type': type},
    );
  }

  Future<void> sendReadReceipt({
    required int messageId,
    required int senderId,
    required int receiverId,
  }) async {
    await request(
      '/messages/read-receipt',
      method: 'POST',
      data: {
        'messageId': messageId,
        'senderId': senderId,
        'receiverId': receiverId,
      },
    );
  }

  Future<List<Map<String, dynamic>>> getFriends() async {
    final list = await request('/friends');
    return (list as List<dynamic>)
        .cast<Map>()
        .map((e) => e.cast<String, dynamic>())
        .toList();
  }

  Future<List<Map<String, dynamic>>> searchUsers(String keyword) async {
    final list = await request('/friends/search', query: {'keyword': keyword});
    return (list as List<dynamic>)
        .cast<Map>()
        .map((e) => e.cast<String, dynamic>())
        .toList();
  }

  Future<void> sendFriendRequest({
    required int toUserId,
    required String message,
  }) async {
    await request(
      '/friends/requests',
      method: 'POST',
      data: {'toUserId': toUserId, 'message': message},
    );
  }

  Future<List<Map<String, dynamic>>> getReceivedRequests() async {
    final list = await request('/friends/requests/received');
    return (list as List<dynamic>)
        .cast<Map>()
        .map((e) => e.cast<String, dynamic>())
        .toList();
  }

  Future<List<Map<String, dynamic>>> getSentRequests() async {
    final list = await request('/friends/requests/sent');
    return (list as List<dynamic>)
        .cast<Map>()
        .map((e) => e.cast<String, dynamic>())
        .toList();
  }

  Future<void> handleFriendRequest({
    required int requestId,
    required int status,
  }) async {
    await request(
      '/friends/requests/$requestId',
      method: 'PUT',
      data: {'status': '$status'},
    );
  }

  Future<void> removeFriend(int friendId) async {
    await request('/friends/$friendId', method: 'DELETE');
  }

  Future<void> updateRemark({
    required int friendId,
    required String remark,
  }) async {
    await request(
      '/friends/$friendId/remark',
      method: 'PUT',
      data: {'remark': remark},
    );
  }

  Future<List<Map<String, dynamic>>> getGroups() async {
    final list = await request('/groups');
    return (list as List<dynamic>)
        .cast<Map>()
        .map((e) => e.cast<String, dynamic>())
        .toList();
  }

  Future<void> createGroup({
    required String name,
    required String description,
    required String avatarUrl,
  }) async {
    await request(
      '/groups',
      method: 'POST',
      data: {'name': name, 'description': description, 'avatarUrl': avatarUrl},
    );
  }

  Future<Map<String, dynamic>> getGroupDetail(int groupId) async {
    final result = await request('/groups/$groupId');
    return (result as Map).cast<String, dynamic>();
  }

  Future<List<Map<String, dynamic>>> getGroupMembers(int groupId) async {
    final list = await request('/groups/$groupId/members');
    return (list as List<dynamic>)
        .cast<Map>()
        .map((e) => e.cast<String, dynamic>())
        .toList();
  }

  Future<void> inviteGroupMember({
    required int groupId,
    required int userId,
    required String groupNickname,
  }) async {
    await request(
      '/groups/$groupId/members',
      method: 'POST',
      data: {'userId': userId, 'groupNickname': groupNickname},
    );
  }

  Future<void> quitGroup(int groupId) async {
    await request('/groups/$groupId/quit', method: 'DELETE');
  }

  Future<void> dissolveGroup(int groupId) async {
    await request('/groups/$groupId', method: 'DELETE');
  }

  Future<void> updateGroup({
    required int groupId,
    required String name,
    required String description,
    required String avatarUrl,
  }) async {
    await request(
      '/groups/$groupId',
      method: 'PUT',
      data: {'name': name, 'description': description, 'avatarUrl': avatarUrl},
    );
  }

  Future<Map<String, dynamic>> getProfile() async {
    final result = await request('/users/me');
    return (result as Map).cast<String, dynamic>();
  }

  Future<Map<String, dynamic>> updateProfile({
    required String displayName,
    required String phone,
    required String avatarUrl,
  }) async {
    final result = await request(
      '/users/me',
      method: 'PUT',
      data: {
        'displayName': displayName,
        'phone': phone,
        'avatarUrl': avatarUrl,
      },
    );
    return (result as Map).cast<String, dynamic>();
  }
}

class WsService {
  WsService(this.session);

  final SessionStore session;
  WebSocketChannel? _channel;
  StreamSubscription? _subscription;
  final StreamController<Map<String, dynamic>> _messages =
      StreamController<Map<String, dynamic>>.broadcast();
  Timer? _heartbeat;
  Timer? _reconnectTimer;
  static const Duration _reconnectInterval = Duration(seconds: 5);
  bool _manualClose = false;
  bool _isDisposed = false;
  bool _isReplacingConnection = false;
  int _connectionSeq = 0;

  Stream<Map<String, dynamic>> get stream => _messages.stream;

  static String _normalizeWsPath(String rawPath) {
    final value = rawPath.trim();
    if (value.isEmpty) return '/api/ws';
    if (value == '/') return '/ws';
    final withLeadingSlash = value.startsWith('/') ? value : '/$value';
    return withLeadingSlash.endsWith('/')
        ? withLeadingSlash.substring(0, withLeadingSlash.length - 1)
        : withLeadingSlash;
  }

  static String _resolveWsUrl() {
    final envWsUrl = kWsUrl.trim();
    if (envWsUrl.isNotEmpty) return envWsUrl;
    if (!kIsWeb) return 'ws://localhost:8089/ws';

    final base = Uri.base;
    final host = base.host;
    if (host.isEmpty) return 'ws://localhost:8089/ws';
    final wsScheme = base.scheme == 'https' ? 'wss' : 'ws';
    final port = base.hasPort ? ':${base.port}' : '';
    final path = _normalizeWsPath(kWsPath);
    return '$wsScheme://$host$port$path';
  }

  void connect() {
    if (_isDisposed) return;
    final userId = session.user?['id'];
    final token = session.token;
    if (userId == null || token == null || token.isEmpty) return;

    _manualClose = false;
    _reconnectTimer?.cancel();
    _heartbeat?.cancel();
    _subscription?.cancel();

    _isReplacingConnection = true;
    _channel?.sink.close();
    _isReplacingConnection = false;

    _channel = WebSocketChannel.connect(Uri.parse(_resolveWsUrl()));
    final currentSeq = ++_connectionSeq;

    _subscription = _channel!.stream.listen(
      (event) {
        final raw = event is String ? event : utf8.decode(event as List<int>);
        final data = jsonDecode(raw);
        if (data is Map<String, dynamic>) {
          _messages.add(data);
        } else if (data is Map) {
          _messages.add(data.cast<String, dynamic>());
        }
      },
      onDone: () => _handleDisconnect(currentSeq),
      onError: (_) => _handleDisconnect(currentSeq),
    );

    _send({
      'type': 1,
      'senderId': int.parse('$userId'),
      'authToken': token,
      'content': 'Login',
    });

    _heartbeat?.cancel();
    _heartbeat = Timer.periodic(const Duration(seconds: 30), (_) {
      _send({'type': 6, 'content': 'ping'});
    });
  }

  void _handleDisconnect(int seq) {
    if (seq != _connectionSeq) return;
    if (_manualClose || _isDisposed || _isReplacingConnection) return;
    _heartbeat?.cancel();
    _scheduleReconnect();
  }

  void _scheduleReconnect() {
    if (_manualClose || _isDisposed) return;
    if (_reconnectTimer?.isActive ?? false) return;
    _reconnectTimer = Timer(_reconnectInterval, () {
      connect();
    });
  }

  void sendChat({
    required int receiverId,
    required int targetType,
    required String content,
    required int messageId,
  }) {
    final senderId = int.parse('${session.user?['id'] ?? 0}');
    _send({
      'type': 3,
      'senderId': senderId,
      'receiverId': receiverId,
      'targetType': targetType,
      'content': content,
      'messageId': messageId,
    });
  }

  void sendReadReceipt({
    required int messageId,
    required int senderId,
    required int receiverId,
  }) {
    _send({
      'type': 7,
      'senderId': receiverId,
      'receiverId': senderId,
      'messageId': messageId,
    });
  }

  void _send(Map<String, dynamic> payload) {
    try {
      _channel?.sink.add(jsonEncode(payload));
    } catch (_) {}
  }

  void dispose() {
    _isDisposed = true;
    _manualClose = true;
    _reconnectTimer?.cancel();
    _heartbeat?.cancel();
    _subscription?.cancel();
    _isReplacingConnection = true;
    _channel?.sink.close();
    _isReplacingConnection = false;
    _messages.close();
  }
}

class LoginPage extends StatefulWidget {
  const LoginPage({super.key, required this.session});

  final SessionStore session;

  @override
  State<LoginPage> createState() => _LoginPageState();
}

class _LoginPageState extends State<LoginPage> {
  late final ImApi api = ImApi(widget.session);
  int tabIndex = 0;
  bool loading = false;
  String info = '';

  final emailController = TextEditingController();
  final passwordController = TextEditingController();
  final codeController = TextEditingController();

  final regEmailController = TextEditingController();
  final regNameController = TextEditingController();
  final regPhoneController = TextEditingController();
  final regPasswordController = TextEditingController();
  final regCodeController = TextEditingController();

  final forgotEmailController = TextEditingController();
  final forgotPasswordController = TextEditingController();
  final forgotCodeController = TextEditingController();

  Timer? codeTimer;
  int countdown = 0;

  @override
  void dispose() {
    for (final c in [
      emailController,
      passwordController,
      codeController,
      regEmailController,
      regNameController,
      regPhoneController,
      regPasswordController,
      regCodeController,
      forgotEmailController,
      forgotPasswordController,
      forgotCodeController,
    ]) {
      c.dispose();
    }
    codeTimer?.cancel();
    super.dispose();
  }

  String _scene() {
    if (tabIndex == 1) return 'REGISTER';
    if (tabIndex == 2) return 'FORGOT_PASSWORD';
    return 'LOGIN';
  }

  String _email() {
    if (tabIndex == 1) return regEmailController.text.trim();
    if (tabIndex == 2) return forgotEmailController.text.trim();
    return emailController.text.trim();
  }

  Future<void> _sendCode() async {
    final email = _email();
    if (email.isEmpty) {
      _show('请先输入邮箱');
      return;
    }
    if (countdown > 0) return;

    setState(() => loading = true);
    try {
      await api.sendCode(email: email, scene: _scene());
      _show('验证码已发送');
      countdown = 60;
      codeTimer?.cancel();
      codeTimer = Timer.periodic(const Duration(seconds: 1), (t) {
        if (!mounted) return;
        setState(() {
          countdown -= 1;
          if (countdown <= 0) {
            countdown = 0;
            t.cancel();
          }
        });
      });
    } catch (e) {
      _show('$e');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  Future<void> _login() async {
    if (emailController.text.trim().isEmpty ||
        passwordController.text.isEmpty ||
        codeController.text.trim().isEmpty) {
      _show('请完整填写登录信息');
      return;
    }
    setState(() => loading = true);
    try {
      final result = await api.login(
        email: emailController.text.trim(),
        password: passwordController.text,
        code: codeController.text.trim(),
      );
      final token = result['token']?.toString();
      final user = result['user'];
      if (token == null || user is! Map<String, dynamic>) {
        throw ApiException('登录返回数据不完整');
      }
      await widget.session.saveLogin(token, user);
    } catch (e) {
      _show('$e');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  Future<void> _register() async {
    if (regEmailController.text.trim().isEmpty ||
        regNameController.text.trim().isEmpty ||
        regPasswordController.text.isEmpty ||
        regCodeController.text.trim().isEmpty) {
      _show('请完整填写注册信息');
      return;
    }
    setState(() => loading = true);
    try {
      await api.register(
        email: regEmailController.text.trim(),
        displayName: regNameController.text.trim(),
        phone: regPhoneController.text.trim(),
        password: regPasswordController.text,
        code: regCodeController.text.trim(),
      );
      _show('注册成功，请切换到登录页');
      setState(() => tabIndex = 0);
    } catch (e) {
      _show('$e');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  Future<void> _forgotPassword() async {
    if (forgotEmailController.text.trim().isEmpty ||
        forgotPasswordController.text.isEmpty ||
        forgotCodeController.text.trim().isEmpty) {
      _show('请完整填写重置信息');
      return;
    }
    setState(() => loading = true);
    try {
      await api.forgotPassword(
        email: forgotEmailController.text.trim(),
        password: forgotPasswordController.text,
        code: forgotCodeController.text.trim(),
      );
      _show('密码重置成功，请登录');
      setState(() => tabIndex = 0);
    } catch (e) {
      _show('$e');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  void _show(String message) {
    if (!mounted) return;
    setState(() => info = message);
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: Container(
        decoration: const BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: [Color(0xFFE4F6F5), Color(0xFFF4F7F9)],
          ),
        ),
        child: SafeArea(
          child: Center(
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 430),
              child: Padding(
                padding: const EdgeInsets.all(18),
                child: Card(
                  color: Colors.white,
                  surfaceTintColor: Colors.white,
                  shape: RoundedRectangleBorder(
                    borderRadius: BorderRadius.circular(24),
                  ),
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(18, 22, 18, 18),
                    child: SingleChildScrollView(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          const Text(
                            'ZChat Mobile',
                            style: TextStyle(
                              fontSize: 28,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                          const SizedBox(height: 8),
                          const Text(
                            '后端兼容接口，iOS 体验优先',
                            style: TextStyle(color: Color(0xFF5E6B76)),
                          ),
                          const SizedBox(height: 18),
                          CupertinoSlidingSegmentedControl<int>(
                            groupValue: tabIndex,
                            children: const {
                              0: Padding(
                                padding: EdgeInsets.symmetric(horizontal: 12),
                                child: Text('登录'),
                              ),
                              1: Padding(
                                padding: EdgeInsets.symmetric(horizontal: 12),
                                child: Text('注册'),
                              ),
                              2: Padding(
                                padding: EdgeInsets.symmetric(horizontal: 12),
                                child: Text('找回'),
                              ),
                            },
                            onValueChanged: (v) {
                              if (v == null) return;
                              setState(() {
                                tabIndex = v;
                                info = '';
                              });
                            },
                          ),
                          const SizedBox(height: 18),
                          if (tabIndex == 0) ...[
                            TextField(
                              controller: emailController,
                              keyboardType: TextInputType.emailAddress,
                              decoration: const InputDecoration(
                                labelText: '邮箱',
                              ),
                            ),
                            const SizedBox(height: 10),
                            TextField(
                              controller: passwordController,
                              obscureText: true,
                              decoration: const InputDecoration(
                                labelText: '密码',
                              ),
                            ),
                            const SizedBox(height: 10),
                            Row(
                              children: [
                                Expanded(
                                  child: TextField(
                                    controller: codeController,
                                    keyboardType: TextInputType.number,
                                    decoration: const InputDecoration(
                                      labelText: '验证码',
                                    ),
                                  ),
                                ),
                                const SizedBox(width: 10),
                                FilledButton.tonal(
                                  onPressed: loading ? null : _sendCode,
                                  child: Text(
                                    countdown > 0 ? '${countdown}s' : '发送验证码',
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 16),
                            FilledButton(
                              onPressed: loading ? null : _login,
                              style: FilledButton.styleFrom(
                                minimumSize: const Size.fromHeight(48),
                              ),
                              child: Text(loading ? '登录中...' : '登录'),
                            ),
                          ],
                          if (tabIndex == 1) ...[
                            TextField(
                              controller: regEmailController,
                              keyboardType: TextInputType.emailAddress,
                              decoration: const InputDecoration(
                                labelText: '邮箱',
                              ),
                            ),
                            const SizedBox(height: 10),
                            TextField(
                              controller: regNameController,
                              decoration: const InputDecoration(
                                labelText: '昵称',
                              ),
                            ),
                            const SizedBox(height: 10),
                            TextField(
                              controller: regPhoneController,
                              decoration: const InputDecoration(
                                labelText: '手机号(可选)',
                              ),
                            ),
                            const SizedBox(height: 10),
                            TextField(
                              controller: regPasswordController,
                              obscureText: true,
                              decoration: const InputDecoration(
                                labelText: '密码',
                              ),
                            ),
                            const SizedBox(height: 10),
                            Row(
                              children: [
                                Expanded(
                                  child: TextField(
                                    controller: regCodeController,
                                    keyboardType: TextInputType.number,
                                    decoration: const InputDecoration(
                                      labelText: '验证码',
                                    ),
                                  ),
                                ),
                                const SizedBox(width: 10),
                                FilledButton.tonal(
                                  onPressed: loading ? null : _sendCode,
                                  child: Text(
                                    countdown > 0 ? '${countdown}s' : '发送验证码',
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 16),
                            FilledButton(
                              onPressed: loading ? null : _register,
                              style: FilledButton.styleFrom(
                                minimumSize: const Size.fromHeight(48),
                              ),
                              child: Text(loading ? '提交中...' : '注册'),
                            ),
                          ],
                          if (tabIndex == 2) ...[
                            TextField(
                              controller: forgotEmailController,
                              keyboardType: TextInputType.emailAddress,
                              decoration: const InputDecoration(
                                labelText: '邮箱',
                              ),
                            ),
                            const SizedBox(height: 10),
                            TextField(
                              controller: forgotPasswordController,
                              obscureText: true,
                              decoration: const InputDecoration(
                                labelText: '新密码',
                              ),
                            ),
                            const SizedBox(height: 10),
                            Row(
                              children: [
                                Expanded(
                                  child: TextField(
                                    controller: forgotCodeController,
                                    keyboardType: TextInputType.number,
                                    decoration: const InputDecoration(
                                      labelText: '验证码',
                                    ),
                                  ),
                                ),
                                const SizedBox(width: 10),
                                FilledButton.tonal(
                                  onPressed: loading ? null : _sendCode,
                                  child: Text(
                                    countdown > 0 ? '${countdown}s' : '发送验证码',
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 16),
                            FilledButton(
                              onPressed: loading ? null : _forgotPassword,
                              style: FilledButton.styleFrom(
                                minimumSize: const Size.fromHeight(48),
                              ),
                              child: Text(loading ? '提交中...' : '重置密码'),
                            ),
                          ],
                          if (info.isNotEmpty) ...[
                            const SizedBox(height: 14),
                            Text(
                              info,
                              style: const TextStyle(color: Color(0xFF5E6B76)),
                            ),
                          ],
                          const SizedBox(height: 8),
                          const Text(
                            '提示: 真机调试请将 API_BASE_URL（和可选 WS_URL）改为局域网地址',
                            style: TextStyle(
                              fontSize: 12,
                              color: Color(0xFF8D99A6),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class HomePage extends StatefulWidget {
  const HomePage({super.key, required this.session});

  final SessionStore session;

  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  late final ImApi api = ImApi(widget.session);
  late final WsService ws = WsService(widget.session);
  int currentIndex = 0;

  @override
  void initState() {
    super.initState();
    ws.connect();
  }

  @override
  void dispose() {
    ws.dispose();
    super.dispose();
  }

  Future<void> _logout() async {
    try {
      await api.logout();
    } catch (_) {}
    ws.dispose();
    unawaited(DesktopShellBridge.setUnreadCount(0));
    await widget.session.logout();
  }

  void _openChat(Map<String, dynamic> conversation) {
    Navigator.of(context).push(
      MaterialPageRoute(
        builder: (_) => ChatPage(
          session: widget.session,
          ws: ws,
          initialConversation: conversation,
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final pages = <Widget>[
      ConversationsTab(api: api, ws: ws, onOpenChat: _openChat),
      FriendsTab(api: api, onOpenChat: _openChat),
      GroupsTab(api: api, onOpenChat: _openChat),
      ProfileTab(session: widget.session, api: api, onLogout: _logout),
    ];

    final titles = ['会话', '好友', '群组', '我的'];
    return Scaffold(
      appBar: AppBar(
        title: Text(titles[currentIndex]),
        actions: [
          if (currentIndex == 0)
            IconButton(
              onPressed: () => setState(() {}),
              icon: const Icon(CupertinoIcons.arrow_clockwise),
            ),
        ],
      ),
      body: pages[currentIndex],
      bottomNavigationBar: NavigationBar(
        selectedIndex: currentIndex,
        onDestinationSelected: (i) => setState(() => currentIndex = i),
        destinations: const [
          NavigationDestination(
            icon: Icon(CupertinoIcons.chat_bubble_2),
            label: '会话',
          ),
          NavigationDestination(
            icon: Icon(CupertinoIcons.person_2),
            label: '好友',
          ),
          NavigationDestination(icon: Icon(CupertinoIcons.group), label: '群组'),
          NavigationDestination(
            icon: Icon(CupertinoIcons.person_crop_circle),
            label: '我的',
          ),
        ],
      ),
    );
  }
}

class ConversationsTab extends StatefulWidget {
  const ConversationsTab({
    super.key,
    required this.api,
    required this.ws,
    required this.onOpenChat,
  });

  final ImApi api;
  final WsService ws;
  final void Function(Map<String, dynamic> conversation) onOpenChat;

  @override
  State<ConversationsTab> createState() => _ConversationsTabState();
}

class _ConversationsTabState extends State<ConversationsTab> {
  List<Map<String, dynamic>> conversations = [];
  bool loading = true;
  StreamSubscription? sub;

  @override
  void initState() {
    super.initState();
    unawaited(_load());
    sub = widget.ws.stream.listen((event) {
      final type = int.tryParse('${event['type']}');
      if (type == 3 || type == 7) {
        unawaited(_load());
      }
    });
  }

  @override
  void dispose() {
    sub?.cancel();
    super.dispose();
  }

  Future<void> _load() async {
    if (!mounted) return;
    setState(() => loading = true);
    try {
      final list = await widget.api.getConversations();
      list.sort(
        (a, b) =>
            ('${b['lastMessageTime']}').compareTo('${a['lastMessageTime']}'),
      );
      int unreadTotal = 0;
      for (final item in list) {
        unreadTotal += int.tryParse('${item['unreadCount'] ?? 0}') ?? 0;
      }
      unawaited(DesktopShellBridge.setUnreadCount(unreadTotal));
      if (!mounted) return;
      setState(() => conversations = list);
    } catch (e) {
      if (!mounted) return;
      _toast('$e');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  void _toast(String message) {
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) {
    if (loading) {
      return const Center(child: CupertinoActivityIndicator());
    }
    if (conversations.isEmpty) {
      return const Center(child: Text('暂无会话，去好友或群组页发起聊天'));
    }

    return RefreshIndicator(
      onRefresh: _load,
      child: ListView.builder(
        padding: const EdgeInsets.all(12),
        itemCount: conversations.length,
        itemBuilder: (_, i) {
          final c = conversations[i];
          final unread = int.tryParse('${c['unreadCount'] ?? 0}') ?? 0;
          final type = int.tryParse('${c['type'] ?? 1}') ?? 1;
          return Card(
            margin: const EdgeInsets.only(bottom: 10),
            child: ListTile(
              onTap: () => widget.onOpenChat(c),
              leading: CircleAvatar(
                backgroundColor: type == 1
                    ? const Color(0xFFDDF3F2)
                    : const Color(0xFFFFF1D6),
                child: Text(
                  initialOf(_name(c)),
                  style: const TextStyle(fontWeight: FontWeight.w700),
                ),
              ),
              title: Text(_name(c)),
              subtitle: Text(
                '${c['lastMessage'] ?? ''}',
                maxLines: 1,
                overflow: TextOverflow.ellipsis,
              ),
              trailing: unread > 0
                  ? CircleAvatar(
                      radius: 11,
                      backgroundColor: const Color(0xFFE53935),
                      child: Text(
                        unread > 99 ? '99+' : '$unread',
                        style: const TextStyle(
                          color: Colors.white,
                          fontSize: 11,
                        ),
                      ),
                    )
                  : null,
            ),
          );
        },
      ),
    );
  }

  String _name(Map<String, dynamic> c) =>
      '${c['targetName'] ?? c['name'] ?? c['displayName'] ?? '未命名会话'}';
}

class ChatPage extends StatefulWidget {
  const ChatPage({
    super.key,
    required this.session,
    required this.ws,
    required this.initialConversation,
  });

  final SessionStore session;
  final WsService ws;
  final Map<String, dynamic> initialConversation;

  @override
  State<ChatPage> createState() => _ChatPageState();
}

class _ChatPageState extends State<ChatPage> {
  late final ImApi api = ImApi(widget.session);
  static const int _pageSize = 30;
  final controller = TextEditingController();
  final scrollController = ScrollController();
  List<Map<String, dynamic>> messages = [];
  bool loading = true;
  bool loadingMore = false;
  bool hasMore = true;
  int currentOffset = 0;
  StreamSubscription? sub;

  int get targetId =>
      int.tryParse('${widget.initialConversation['targetId'] ?? 0}') ?? 0;
  int get type =>
      int.tryParse('${widget.initialConversation['type'] ?? 1}') ?? 1;
  int get myId => int.tryParse('${widget.session.user?['id'] ?? 0}') ?? 0;
  String get title =>
      '${widget.initialConversation['targetName'] ?? widget.initialConversation['name'] ?? '聊天'}';
  String? get myAvatarUrl => widget.session.user?['avatarUrl']?.toString();
  String? get peerAvatarUrl =>
      widget.initialConversation['targetAvatar']?.toString();

  @override
  void initState() {
    super.initState();
    scrollController.addListener(_onScroll);
    unawaited(_loadInitial());
    sub = widget.ws.stream.listen((event) {
      final eventType = int.tryParse('${event['type']}') ?? 0;
      if (eventType == 3) {
        final msgTargetType = int.tryParse('${event['targetType'] ?? 0}') ?? 0;
        final senderId = int.tryParse('${event['senderId'] ?? 0}') ?? 0;
        final receiverId = int.tryParse('${event['receiverId'] ?? 0}') ?? 0;
        final currentTarget = msgTargetType == 2 ? receiverId : senderId;
        if (msgTargetType == type && currentTarget == targetId) {
          setState(() {
            _upsertMessage({
              'id': event['messageId'],
              'senderId': senderId,
              'receiverId': receiverId,
              'content': '${event['content'] ?? ''}',
              'createdAt': DateTime.now().toIso8601String(),
              'me': false,
              'status': 0,
            });
          });
          _scrollToBottom();
        }
      }
      if (eventType == 7) {
        final mid = '${event['messageId']}';
        for (final m in messages) {
          if ('${m['id']}' == mid) {
            m['status'] = 1;
          }
        }
        setState(() {});
      }
    });
  }

  @override
  void dispose() {
    controller.dispose();
    scrollController.removeListener(_onScroll);
    scrollController.dispose();
    sub?.cancel();
    super.dispose();
  }

  Future<void> _loadInitial() async {
    setState(() => loading = true);
    try {
      currentOffset = 0;
      hasMore = true;
      final list = await api.getMessages(
        targetId: targetId,
        type: type,
        limit: _pageSize,
        offset: 0,
      );
      currentOffset = list.length;
      hasMore = list.length >= _pageSize;
      list.sort((a, b) => ('${a['createdAt']}').compareTo('${b['createdAt']}'));
      setState(() {
        messages = _dedupeByMessageId(list);
      });
      await api.clearUnread(targetId: targetId, type: type);
      for (final m in list) {
        if (!(m['me'] == true) && int.tryParse('${m['status']}') == 0) {
          final messageId = int.tryParse('${m['id']}');
          final senderId = int.tryParse('${m['senderId']}');
          if (messageId != null && senderId != null) {
            unawaited(
              api.sendReadReceipt(
                messageId: messageId,
                senderId: senderId,
                receiverId: myId,
              ),
            );
            widget.ws.sendReadReceipt(
              messageId: messageId,
              senderId: senderId,
              receiverId: myId,
            );
          }
        }
      }
      _scrollToBottom();
    } catch (e) {
      _toast('$e');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  Future<void> _loadMore() async {
    if (loading || loadingMore || !hasMore || !scrollController.hasClients) {
      return;
    }
    final beforeMaxExtent = scrollController.position.maxScrollExtent;
    final beforePixels = scrollController.position.pixels;

    setState(() => loadingMore = true);
    try {
      final list = await api.getMessages(
        targetId: targetId,
        type: type,
        limit: _pageSize,
        offset: currentOffset,
      );
      if (list.isEmpty) {
        hasMore = false;
        return;
      }
      currentOffset += list.length;
      hasMore = list.length >= _pageSize;

      list.sort((a, b) => ('${a['createdAt']}').compareTo('${b['createdAt']}'));
      setState(() {
        messages = _dedupeByMessageId([...list, ...messages]);
      });

      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (!scrollController.hasClients) return;
        final afterMaxExtent = scrollController.position.maxScrollExtent;
        final delta = afterMaxExtent - beforeMaxExtent;
        final target = beforePixels + delta;
        scrollController.jumpTo(
          target.clamp(
            scrollController.position.minScrollExtent,
            scrollController.position.maxScrollExtent,
          ),
        );
      });
    } catch (e) {
      _toast('$e');
    } finally {
      if (mounted) setState(() => loadingMore = false);
    }
  }

  void _onScroll() {
    if (!scrollController.hasClients) return;
    if (scrollController.position.pixels <= 80) {
      unawaited(_loadMore());
    }
  }

  Future<void> _send() async {
    final text = controller.text.trim();
    if (text.isEmpty) return;
    controller.clear();

    try {
      final messageId = await api.sendMessage(
        receiverId: targetId,
        type: type,
        content: text,
      );
      widget.ws.sendChat(
        receiverId: targetId,
        targetType: type,
        content: text,
        messageId: messageId,
      );

      setState(() {
        _upsertMessage({
          'id': messageId,
          'senderId': myId,
          'receiverId': targetId,
          'content': text,
          'createdAt': DateTime.now().toIso8601String(),
          'me': true,
          'status': 0,
        });
      });
      _scrollToBottom();
    } catch (e) {
      _toast('$e');
    }
  }

  void _toast(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  void _scrollToBottom() {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!scrollController.hasClients) return;
      scrollController.animateTo(
        scrollController.position.maxScrollExtent,
        duration: const Duration(milliseconds: 180),
        curve: Curves.easeOut,
      );
    });
  }

  void _upsertMessage(Map<String, dynamic> msg) {
    final id = '${msg['id'] ?? ''}';
    if (id.isEmpty) {
      messages.add(msg);
      return;
    }
    final index = messages.indexWhere((m) => '${m['id'] ?? ''}' == id);
    if (index == -1) {
      messages.add(msg);
      return;
    }
    messages[index] = {...messages[index], ...msg};
  }

  List<Map<String, dynamic>> _dedupeByMessageId(
    List<Map<String, dynamic>> source,
  ) {
    final map = <String, Map<String, dynamic>>{};
    final noId = <Map<String, dynamic>>[];
    for (final item in source) {
      final id = '${item['id'] ?? ''}';
      if (id.isEmpty) {
        noId.add(item);
      } else {
        map[id] = item;
      }
    }
    final merged = <Map<String, dynamic>>[...map.values, ...noId];
    merged.sort((a, b) => ('${a['createdAt']}').compareTo('${b['createdAt']}'));
    return merged;
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(title)),
      body: Column(
        children: [
          Expanded(
            child: loading
                ? const Center(child: CupertinoActivityIndicator())
                : ListView.builder(
                    controller: scrollController,
                    padding: const EdgeInsets.all(12),
                    itemCount: messages.length + 1,
                    itemBuilder: (_, i) {
                      if (i == 0) {
                        if (loadingMore) {
                          return const Padding(
                            padding: EdgeInsets.only(bottom: 8),
                            child: Center(child: CupertinoActivityIndicator()),
                          );
                        }
                        if (!hasMore) {
                          return const Padding(
                            padding: EdgeInsets.only(bottom: 8),
                            child: Center(
                              child: Text(
                                '没有更多消息了',
                                style: TextStyle(
                                  fontSize: 12,
                                  color: Color(0xFF8D99A6),
                                ),
                              ),
                            ),
                          );
                        }
                        return const SizedBox(height: 8);
                      }

                      final m = messages[i - 1];
                      final me = m['me'] == true;
                      final bubble = Container(
                        margin: const EdgeInsets.only(bottom: 8),
                        padding: const EdgeInsets.symmetric(
                          horizontal: 12,
                          vertical: 9,
                        ),
                        constraints: BoxConstraints(
                          maxWidth: MediaQuery.of(context).size.width * 0.64,
                        ),
                        decoration: BoxDecoration(
                          color: me ? const Color(0xFF0A7F78) : Colors.white,
                          borderRadius: BorderRadius.circular(14),
                        ),
                        child: Column(
                          crossAxisAlignment: me
                              ? CrossAxisAlignment.end
                              : CrossAxisAlignment.start,
                          children: [
                            Text(
                              '${m['content'] ?? ''}',
                              style: TextStyle(
                                color: me
                                    ? Colors.white
                                    : const Color(0xFF17202A),
                                fontSize: 15,
                              ),
                            ),
                            if (me) ...[
                              const SizedBox(height: 2),
                              Text(
                                int.tryParse('${m['status']}') == 1
                                    ? '已读'
                                    : '送达中',
                                style: TextStyle(
                                  color: Colors.white.withValues(alpha: 0.8),
                                  fontSize: 11,
                                ),
                              ),
                            ],
                          ],
                        ),
                      );
                      final avatar = buildAvatar(
                        imageUrl: me ? myAvatarUrl : peerAvatarUrl,
                        fallbackText: me
                            ? '${widget.session.user?['displayName'] ?? '我'}'
                            : title,
                        isCircle: widget.session.isAvatarCircle,
                        size: 32,
                      );
                      return Row(
                        mainAxisAlignment: me
                            ? MainAxisAlignment.end
                            : MainAxisAlignment.start,
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: me
                            ? [bubble, const SizedBox(width: 8), avatar]
                            : [avatar, const SizedBox(width: 8), bubble],
                      );
                    },
                  ),
          ),
          SafeArea(
            top: false,
            child: Container(
              padding: const EdgeInsets.fromLTRB(10, 8, 10, 10),
              decoration: const BoxDecoration(color: Colors.white),
              child: Row(
                children: [
                  Expanded(
                    child: TextField(
                      controller: controller,
                      minLines: 1,
                      maxLines: 4,
                      decoration: const InputDecoration(hintText: '输入消息...'),
                    ),
                  ),
                  const SizedBox(width: 8),
                  FilledButton(
                    onPressed: _send,
                    style: FilledButton.styleFrom(
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(14),
                      ),
                    ),
                    child: const Text('发送'),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class FriendsTab extends StatefulWidget {
  const FriendsTab({super.key, required this.api, required this.onOpenChat});

  final ImApi api;
  final void Function(Map<String, dynamic> conversation) onOpenChat;

  @override
  State<FriendsTab> createState() => _FriendsTabState();
}

class _FriendsTabState extends State<FriendsTab> {
  final searchController = TextEditingController();
  List<Map<String, dynamic>> friends = [];
  List<Map<String, dynamic>> received = [];
  List<Map<String, dynamic>> sent = [];
  List<Map<String, dynamic>> searchResults = [];
  bool loading = true;

  @override
  void initState() {
    super.initState();
    unawaited(_load());
  }

  @override
  void dispose() {
    searchController.dispose();
    super.dispose();
  }

  Future<void> _load() async {
    setState(() => loading = true);
    try {
      final result = await Future.wait([
        widget.api.getFriends(),
        widget.api.getReceivedRequests(),
        widget.api.getSentRequests(),
      ]);
      setState(() {
        friends = result[0];
        received = result[1];
        sent = result[2];
      });
    } catch (e) {
      _toast('$e');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  Future<void> _search() async {
    final keyword = searchController.text.trim();
    if (keyword.isEmpty) {
      setState(() => searchResults = []);
      return;
    }
    try {
      final result = await widget.api.searchUsers(keyword);
      setState(() => searchResults = result);
    } catch (e) {
      _toast('$e');
    }
  }

  Future<void> _sendRequest(int userId) async {
    try {
      await widget.api.sendFriendRequest(toUserId: userId, message: '请求添加你为好友');
      _toast('好友申请已发送');
      await _load();
      await _search();
    } catch (e) {
      _toast('$e');
    }
  }

  Future<void> _handleRequest(int requestId, int status) async {
    try {
      await widget.api.handleFriendRequest(
        requestId: requestId,
        status: status,
      );
      _toast(status == 1 ? '已同意' : '已拒绝');
      await _load();
    } catch (e) {
      _toast('$e');
    }
  }

  Future<void> _updateRemark(Map<String, dynamic> friend) async {
    final text = TextEditingController(text: '${friend['remark'] ?? ''}');
    final remark = await showDialog<String>(
      context: context,
      builder: (_) => AlertDialog(
        title: const Text('编辑备注'),
        content: TextField(
          controller: text,
          decoration: const InputDecoration(labelText: '备注'),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context),
            child: const Text('取消'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, text.text.trim()),
            child: const Text('保存'),
          ),
        ],
      ),
    );
    if (remark == null) return;

    try {
      final friendId = int.tryParse('${friend['friendId'] ?? friend['id']}');
      if (friendId == null) return;
      await widget.api.updateRemark(friendId: friendId, remark: remark);
      _toast('备注已更新');
      await _load();
    } catch (e) {
      _toast('$e');
    }
  }

  Future<void> _removeFriend(Map<String, dynamic> friend) async {
    final ok = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: const Text('删除好友'),
        content: const Text('确认删除该好友？'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('取消'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('删除'),
          ),
        ],
      ),
    );
    if (ok != true) return;

    try {
      final friendId = int.tryParse('${friend['friendId'] ?? friend['id']}');
      if (friendId == null) return;
      await widget.api.removeFriend(friendId);
      _toast('好友已删除');
      await _load();
    } catch (e) {
      _toast('$e');
    }
  }

  Future<void> _openFriendChat(Map<String, dynamic> friend) async {
    final targetId = int.tryParse('${friend['friendId'] ?? friend['id']}');
    if (targetId == null) return;
    try {
      final conv = await widget.api.createConversation(
        targetId: targetId,
        type: 1,
      );
      conv['targetName'] =
          friend['remark'] ??
          friend['friendDisplayName'] ??
          friend['displayName'] ??
          '好友';
      widget.onOpenChat(conv);
    } catch (e) {
      _toast('$e');
    }
  }

  void _toast(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) {
    if (loading) return const Center(child: CupertinoActivityIndicator());

    return RefreshIndicator(
      onRefresh: _load,
      child: ListView(
        padding: const EdgeInsets.all(12),
        children: [
          Row(
            children: [
              Expanded(
                child: TextField(
                  controller: searchController,
                  decoration: const InputDecoration(hintText: '搜索用户（邮箱/昵称）'),
                  onSubmitted: (_) => _search(),
                ),
              ),
              const SizedBox(width: 8),
              FilledButton.tonal(onPressed: _search, child: const Text('搜索')),
            ],
          ),
          if (searchResults.isNotEmpty) ...[
            const SizedBox(height: 12),
            const Text('搜索结果', style: TextStyle(fontWeight: FontWeight.w700)),
            const SizedBox(height: 8),
            ...searchResults.map((u) {
              return Card(
                child: ListTile(
                  title: Text('${u['displayName'] ?? '用户'}'),
                  subtitle: Text('${u['email'] ?? ''}'),
                  trailing: FilledButton.tonal(
                    onPressed: () => _sendRequest(int.parse('${u['id']}')),
                    child: const Text('加好友'),
                  ),
                ),
              );
            }),
          ],
          const SizedBox(height: 12),
          ExpansionTile(
            tilePadding: EdgeInsets.zero,
            title: Text('收到的申请 (${received.length})'),
            children: received.isEmpty
                ? [const ListTile(title: Text('暂无申请'))]
                : received.map((r) {
                    final requestId = int.tryParse('${r['id']}') ?? 0;
                    return ListTile(
                      title: Text('${r['fromUserDisplayName'] ?? '用户'}'),
                      subtitle: Text('${r['message'] ?? ''}'),
                      trailing: Wrap(
                        spacing: 8,
                        children: [
                          TextButton(
                            onPressed: () => _handleRequest(requestId, 2),
                            child: const Text('拒绝'),
                          ),
                          FilledButton.tonal(
                            onPressed: () => _handleRequest(requestId, 1),
                            child: const Text('同意'),
                          ),
                        ],
                      ),
                    );
                  }).toList(),
          ),
          ExpansionTile(
            tilePadding: EdgeInsets.zero,
            title: Text('发送的申请 (${sent.length})'),
            children: sent.isEmpty
                ? [const ListTile(title: Text('暂无记录'))]
                : sent.map((r) {
                    final status = int.tryParse('${r['status']}') ?? 0;
                    final statusText = status == 0
                        ? '待处理'
                        : (status == 1 ? '已同意' : '已拒绝');
                    return ListTile(
                      title: Text('${r['toUserDisplayName'] ?? '用户'}'),
                      subtitle: Text('${r['message'] ?? ''}'),
                      trailing: Text(statusText),
                    );
                  }).toList(),
          ),
          const SizedBox(height: 12),
          Text(
            '我的好友 (${friends.length})',
            style: const TextStyle(fontWeight: FontWeight.w700),
          ),
          const SizedBox(height: 8),
          if (friends.isEmpty) const Card(child: ListTile(title: Text('暂无好友'))),
          ...friends.map((f) {
            final display = '${f['remark'] ?? f['friendDisplayName'] ?? '好友'}';
            return Card(
              child: ListTile(
                leading: CircleAvatar(child: Text(initialOf(display))),
                title: Text(display),
                subtitle: Text('${f['friendEmail'] ?? ''}'),
                onTap: () => _openFriendChat(f),
                trailing: PopupMenuButton<String>(
                  onSelected: (v) {
                    if (v == 'remark') unawaited(_updateRemark(f));
                    if (v == 'remove') unawaited(_removeFriend(f));
                  },
                  itemBuilder: (_) => const [
                    PopupMenuItem(value: 'remark', child: Text('编辑备注')),
                    PopupMenuItem(value: 'remove', child: Text('删除好友')),
                  ],
                ),
              ),
            );
          }),
        ],
      ),
    );
  }
}

class GroupsTab extends StatefulWidget {
  const GroupsTab({super.key, required this.api, required this.onOpenChat});

  final ImApi api;
  final void Function(Map<String, dynamic> conversation) onOpenChat;

  @override
  State<GroupsTab> createState() => _GroupsTabState();
}

class _GroupsTabState extends State<GroupsTab> {
  List<Map<String, dynamic>> groups = [];
  bool loading = true;

  @override
  void initState() {
    super.initState();
    unawaited(_load());
  }

  Future<void> _load() async {
    setState(() => loading = true);
    try {
      final list = await widget.api.getGroups();
      setState(() => groups = list);
    } catch (e) {
      _toast('$e');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  Future<void> _createGroup() async {
    final nameController = TextEditingController();
    final descController = TextEditingController();
    final avatarController = TextEditingController();

    final ok = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: const Text('创建群组'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            TextField(
              controller: nameController,
              decoration: const InputDecoration(labelText: '群名称'),
            ),
            const SizedBox(height: 8),
            TextField(
              controller: descController,
              decoration: const InputDecoration(labelText: '描述'),
            ),
            const SizedBox(height: 8),
            TextField(
              controller: avatarController,
              decoration: const InputDecoration(labelText: '头像URL'),
            ),
          ],
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('取消'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('创建'),
          ),
        ],
      ),
    );

    if (ok != true) return;
    if (nameController.text.trim().isEmpty) {
      _toast('请输入群名称');
      return;
    }

    try {
      await widget.api.createGroup(
        name: nameController.text.trim(),
        description: descController.text.trim(),
        avatarUrl: avatarController.text.trim(),
      );
      _toast('群组创建成功');
      await _load();
    } catch (e) {
      _toast('$e');
    }
  }

  Future<void> _openGroupDetail(Map<String, dynamic> group) async {
    final gid = int.tryParse('${group['id'] ?? 0}') ?? 0;
    try {
      final detail = await widget.api.getGroupDetail(gid);
      final members = await widget.api.getGroupMembers(gid);
      if (!mounted) return;
      await showModalBottomSheet<void>(
        context: context,
        isScrollControlled: true,
        showDragHandle: true,
        builder: (_) {
          final nameController = TextEditingController(
            text: '${detail['name'] ?? ''}',
          );
          final descController = TextEditingController(
            text: '${detail['description'] ?? ''}',
          );
          final avatarController = TextEditingController(
            text: '${detail['avatarUrl'] ?? ''}',
          );
          final inviteUserId = TextEditingController();
          final inviteNickname = TextEditingController();

          return Padding(
            padding: EdgeInsets.only(
              left: 16,
              right: 16,
              bottom: MediaQuery.of(context).viewInsets.bottom + 20,
            ),
            child: SingleChildScrollView(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    '群信息',
                    style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700),
                  ),
                  const SizedBox(height: 10),
                  TextField(
                    controller: nameController,
                    decoration: const InputDecoration(labelText: '群名称'),
                  ),
                  const SizedBox(height: 8),
                  TextField(
                    controller: descController,
                    decoration: const InputDecoration(labelText: '描述'),
                  ),
                  const SizedBox(height: 8),
                  TextField(
                    controller: avatarController,
                    decoration: const InputDecoration(labelText: '头像URL'),
                  ),
                  const SizedBox(height: 8),
                  Row(
                    children: [
                      FilledButton.tonal(
                        onPressed: () async {
                          try {
                            await widget.api.updateGroup(
                              groupId: gid,
                              name: nameController.text.trim(),
                              description: descController.text.trim(),
                              avatarUrl: avatarController.text.trim(),
                            );
                            if (!mounted) return;
                            Navigator.pop(context);
                            _toast('群信息已更新');
                            await _load();
                          } catch (e) {
                            _toast('$e');
                          }
                        },
                        child: const Text('保存群信息'),
                      ),
                      const SizedBox(width: 8),
                      TextButton(
                        onPressed: () async {
                          try {
                            await widget.api.quitGroup(gid);
                            if (!mounted) return;
                            Navigator.pop(context);
                            _toast('已退出群组');
                            await _load();
                          } catch (e) {
                            _toast('$e');
                          }
                        },
                        child: const Text('退出群组'),
                      ),
                      TextButton(
                        onPressed: () async {
                          try {
                            await widget.api.dissolveGroup(gid);
                            if (!mounted) return;
                            Navigator.pop(context);
                            _toast('群组已解散');
                            await _load();
                          } catch (e) {
                            _toast('$e');
                          }
                        },
                        child: const Text('解散群组'),
                      ),
                    ],
                  ),
                  const Divider(height: 24),
                  const Text(
                    '邀请成员',
                    style: TextStyle(fontWeight: FontWeight.w700),
                  ),
                  const SizedBox(height: 8),
                  TextField(
                    controller: inviteUserId,
                    decoration: const InputDecoration(labelText: '用户ID'),
                  ),
                  const SizedBox(height: 8),
                  TextField(
                    controller: inviteNickname,
                    decoration: const InputDecoration(labelText: '群昵称(可选)'),
                  ),
                  const SizedBox(height: 8),
                  FilledButton.tonal(
                    onPressed: () async {
                      final uid = int.tryParse(inviteUserId.text.trim());
                      if (uid == null) {
                        _toast('请输入合法用户ID');
                        return;
                      }
                      try {
                        await widget.api.inviteGroupMember(
                          groupId: gid,
                          userId: uid,
                          groupNickname: inviteNickname.text.trim(),
                        );
                        if (!mounted) return;
                        Navigator.pop(context);
                        _toast('邀请成功');
                        await _load();
                      } catch (e) {
                        _toast('$e');
                      }
                    },
                    child: const Text('邀请入群'),
                  ),
                  const Divider(height: 24),
                  Text(
                    '成员列表 (${members.length})',
                    style: const TextStyle(fontWeight: FontWeight.w700),
                  ),
                  const SizedBox(height: 8),
                  ...members.map((m) {
                    final role = int.tryParse('${m['role'] ?? 0}') ?? 0;
                    final roleText = role == 2
                        ? '群主'
                        : (role == 1 ? '管理员' : '成员');
                    return ListTile(
                      contentPadding: EdgeInsets.zero,
                      title: Text(
                        '${m['userDisplayName'] ?? m['userEmail'] ?? m['userId']}',
                      ),
                      subtitle: Text('角色: $roleText'),
                    );
                  }),
                  const SizedBox(height: 12),
                ],
              ),
            ),
          );
        },
      );
    } catch (e) {
      _toast('$e');
    }
  }

  Future<void> _openGroupChat(Map<String, dynamic> group) async {
    final gid = int.tryParse('${group['id'] ?? 0}') ?? 0;
    try {
      final conv = await widget.api.createConversation(targetId: gid, type: 2);
      conv['targetName'] = '${group['name'] ?? '群组'}';
      widget.onOpenChat(conv);
    } catch (e) {
      _toast('$e');
    }
  }

  void _toast(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) {
    if (loading) return const Center(child: CupertinoActivityIndicator());
    return Scaffold(
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _createGroup,
        label: const Text('创建群组'),
        icon: const Icon(CupertinoIcons.add),
      ),
      body: RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          padding: const EdgeInsets.all(12),
          children: [
            Text(
              '我的群组 (${groups.length})',
              style: const TextStyle(fontWeight: FontWeight.w700),
            ),
            const SizedBox(height: 8),
            if (groups.isEmpty)
              const Card(child: ListTile(title: Text('暂无群组，点击右下角创建'))),
            ...groups.map((g) {
              final name = '${g['name'] ?? '群组'}';
              final count = g['memberCount'] ?? 0;
              return Card(
                child: ListTile(
                  title: Text(name),
                  subtitle: Text('$count 人'),
                  leading: CircleAvatar(
                    backgroundColor: const Color(0xFFFFF1D6),
                    child: Text(initialOf(name, fallback: '群')),
                  ),
                  trailing: Wrap(
                    spacing: 4,
                    children: [
                      IconButton(
                        icon: const Icon(CupertinoIcons.chat_bubble_2_fill),
                        onPressed: () => _openGroupChat(g),
                      ),
                      IconButton(
                        icon: const Icon(CupertinoIcons.info_circle),
                        onPressed: () => _openGroupDetail(g),
                      ),
                    ],
                  ),
                ),
              );
            }),
          ],
        ),
      ),
    );
  }
}

class ProfileTab extends StatefulWidget {
  const ProfileTab({
    super.key,
    required this.session,
    required this.api,
    required this.onLogout,
  });

  final SessionStore session;
  final ImApi api;
  final Future<void> Function() onLogout;

  @override
  State<ProfileTab> createState() => _ProfileTabState();
}

class _ProfileTabState extends State<ProfileTab> {
  final nameController = TextEditingController();
  final phoneController = TextEditingController();
  final avatarController = TextEditingController();
  bool loading = true;
  bool saving = false;

  @override
  void initState() {
    super.initState();
    unawaited(_load());
  }

  @override
  void dispose() {
    nameController.dispose();
    phoneController.dispose();
    avatarController.dispose();
    super.dispose();
  }

  Future<void> _load() async {
    setState(() => loading = true);
    try {
      final profile = await widget.api.getProfile();
      await widget.session.updateUser(profile);
      nameController.text = '${profile['displayName'] ?? ''}';
      phoneController.text = '${profile['phone'] ?? ''}';
      avatarController.text = '${profile['avatarUrl'] ?? ''}';
    } catch (e) {
      _toast('$e');
    } finally {
      if (mounted) setState(() => loading = false);
    }
  }

  Future<void> _save() async {
    if (nameController.text.trim().isEmpty) {
      _toast('昵称不能为空');
      return;
    }
    setState(() => saving = true);
    try {
      final profile = await widget.api.updateProfile(
        displayName: nameController.text.trim(),
        phone: phoneController.text.trim(),
        avatarUrl: avatarController.text.trim(),
      );
      await widget.session.updateUser(profile);
      _toast('资料已更新');
    } catch (e) {
      _toast('$e');
    } finally {
      if (mounted) setState(() => saving = false);
    }
  }

  Future<void> _logout() async {
    await widget.onLogout();
  }

  void _toast(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) {
    final email = '${widget.session.user?['email'] ?? ''}';
    if (loading) return const Center(child: CupertinoActivityIndicator());

    return RefreshIndicator(
      onRefresh: _load,
      child: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          const SizedBox(height: 12),
          Center(
            child: buildAvatar(
              imageUrl: avatarController.text.trim(),
              fallbackText: nameController.text,
              isCircle: widget.session.isAvatarCircle,
              size: 72,
              textStyle: const TextStyle(
                fontSize: 26,
                fontWeight: FontWeight.w700,
              ),
            ),
          ),
          const SizedBox(height: 12),
          CupertinoSlidingSegmentedControl<String>(
            groupValue: widget.session.avatarShape,
            children: const {
              'rounded': Padding(
                padding: EdgeInsets.symmetric(horizontal: 10),
                child: Text('圆角矩形'),
              ),
              'circle': Padding(
                padding: EdgeInsets.symmetric(horizontal: 10),
                child: Text('圆形'),
              ),
            },
            onValueChanged: (value) {
              if (value == null) return;
              unawaited(widget.session.updateAvatarShape(value));
              setState(() {});
            },
          ),
          const SizedBox(height: 12),
          Text(
            email,
            textAlign: TextAlign.center,
            style: const TextStyle(color: Color(0xFF6B7782)),
          ),
          const SizedBox(height: 18),
          TextField(
            controller: nameController,
            decoration: const InputDecoration(labelText: '昵称'),
          ),
          const SizedBox(height: 10),
          TextField(
            controller: phoneController,
            decoration: const InputDecoration(labelText: '手机号'),
          ),
          const SizedBox(height: 10),
          TextField(
            controller: avatarController,
            decoration: const InputDecoration(labelText: '头像URL'),
          ),
          const SizedBox(height: 14),
          FilledButton(
            onPressed: saving ? null : _save,
            style: FilledButton.styleFrom(
              minimumSize: const Size.fromHeight(48),
            ),
            child: Text(saving ? '保存中...' : '保存资料'),
          ),
          const SizedBox(height: 10),
          OutlinedButton(
            onPressed: _logout,
            style: OutlinedButton.styleFrom(
              minimumSize: const Size.fromHeight(46),
            ),
            child: const Text('退出登录'),
          ),
        ],
      ),
    );
  }
}
