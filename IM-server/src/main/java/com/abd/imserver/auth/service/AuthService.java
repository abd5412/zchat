package com.abd.imserver.auth.service;

import com.abd.imserver.auth.model.AuthCodeScene;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.common.redis.RedisKeys;
import com.abd.imserver.user.model.UserProfile;
import com.abd.imserver.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final Duration TOKEN_TTL = Duration.ofDays(7);
    private static final Duration VERIFY_CODE_TTL = Duration.ofMinutes(5);

    // 频率限制配置
    private static final int IP_RATE_LIMIT = 10; // 同一IP每分钟最多10次
    private static final int EMAIL_RATE_LIMIT = 3; // 同一邮箱每分钟最多3次
    private static final int GLOBAL_RATE_LIMIT = 100; // 全局每分钟最多100次
    private static final Duration RATE_LIMIT_TTL = Duration.ofMinutes(1); // 频率限制时间窗口

    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;
    private final JavaMailSender mailSender;
    private final String mailFrom;

    public AuthService(
            UserRepository userRepository,
            StringRedisTemplate redisTemplate,
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String mailFrom
    ) {
        this.userRepository = userRepository;
        this.redisTemplate = redisTemplate;
        this.mailSender = mailSender;
        this.mailFrom = mailFrom;
    }

    /**
     * 检查频率限制
     */
    private void checkRateLimit(String clientIp, String email) {
        // 检查IP频率限制
        String ipKey = RedisKeys.ipRateLimit(clientIp);
        Integer ipCount = getRateLimitCount(ipKey);
        if (ipCount >= IP_RATE_LIMIT) {
            log.warn("IP rate limit exceeded: {} (count: {})", clientIp, ipCount);
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后再试");
        }

        // 检查邮箱频率限制
        String emailKey = RedisKeys.emailRateLimit(email);
        Integer emailCount = getRateLimitCount(emailKey);
        if (emailCount >= EMAIL_RATE_LIMIT) {
            log.warn("Email rate limit exceeded: {} (count: {})", email, emailCount);
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "验证码发送过于频繁，请稍后再试");
        }

        // 检查全局频率限制
        String globalKey = RedisKeys.globalRateLimit();
        Integer globalCount = getRateLimitCount(globalKey);
        if (globalCount >= GLOBAL_RATE_LIMIT) {
            log.warn("Global rate limit exceeded: (count: {})", globalCount);
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "服务繁忙，请稍后再试");
        }

        // 递增计数器
        incrementRateLimit(ipKey);
        incrementRateLimit(emailKey);
        incrementRateLimit(globalKey);
    }

    /**
     * 获取频率限制计数
     */
    private Integer getRateLimitCount(String key) {
        String count = redisTemplate.opsForValue().get(key);
        return count != null ? Integer.parseInt(count) : 0;
    }

    /**
     * 递增频率限制计数
     */
    private void incrementRateLimit(String key) {
        redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, RATE_LIMIT_TTL);
    }

    public void sendCode(String email, AuthCodeScene scene, String clientIp) {
        String normalizedEmail = normalizeEmail(email);

        // 检查频率限制
        checkRateLimit(clientIp, normalizedEmail);

        String code = generateVerifyCode();
        redisTemplate.opsForValue().set(RedisKeys.authCode(scene, normalizedEmail), code, VERIFY_CODE_TTL);

        if (mailFrom != null && !mailFrom.isEmpty() && mailSender != null) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(normalizedEmail);
            message.setSubject("IM 验证码");
            message.setText(buildCodeContent(scene, code));
            try {
                mailSender.send(message);
                log.info("send verify code success, scene={}, email={}", scene, normalizedEmail);
            } catch (MailException ex) {
                log.error("send verify code failed, scene={}, email={}", scene, normalizedEmail, ex);
                throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "发送验证码失败");
            }
        } else {
            log.info("Mail service not configured. Verification code for {} is {}", normalizedEmail, code);
        }
    }

    public Map<String, Object> register(
            String email,
            String rawPassword,
            String displayName,
            String phone,
            String code
    ) {
        String normalizedEmail = normalizeEmail(email);
        validateCodeOrThrow(AuthCodeScene.REGISTER, normalizedEmail, code);
        log.info("register attempt, email={}", normalizedEmail);
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            log.warn("register failed, email already registered, email={}", normalizedEmail);
            throw new BusinessException(HttpStatus.BAD_REQUEST, "邮箱已注册");
        }

        Long userId = userRepository.create(
                normalizedEmail,
                hash(rawPassword),
                normalizeDisplayName(displayName),
                normalizePhone(phone)
        );
        log.info("register success, userId={}, email={}", userId, normalizedEmail);
        Map<String, Object> response = new HashMap<>();
        response.put("message", "注册成功");
        response.put("userId", userId);
        return response;
    }

    public Map<String, Object> login(String email, String rawPassword, String code) {
        String normalizedEmail = normalizeEmail(email);
        validateCodeOrThrow(AuthCodeScene.LOGIN, normalizedEmail, code);
        log.info("login attempt, email={}", normalizedEmail);
        UserProfile user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "邮箱或密码错误"));

        if (!hash(rawPassword).equals(user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "邮箱或密码错误");
        }

        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "用户已被禁用");
        }

        userRepository.updateLastLoginAt(user.getId());
        String token = issueToken(user.getId());
        log.info("login success, userId={}, email={}", user.getId(), normalizedEmail);

        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("user", sanitize(user));
        return response;
    }

    public Map<String, Object> forgotPassword(String email, String code, String password) {
        String normalizedEmail = normalizeEmail(email);
        validateCodeOrThrow(AuthCodeScene.FORGOT_PASSWORD, normalizedEmail, code);
        com.abd.imserver.user.model.UserProfile user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "邮箱未注册"));
        userRepository.updatePassword(user.getId(), hash(password));
        Map<String, Object> response = new HashMap<>();
        response.put("message", "密码重置成功");
        return response;
    }

    public Optional<Long> logout(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        if (token.isEmpty()) {
            return Optional.empty();
        }

        String userIdValue = redisTemplate.opsForValue().get(RedisKeys.authToken(token));
        if (userIdValue == null || userIdValue.isEmpty()) {
            return Optional.empty();
        }

        Long userId;
        try {
            userId = Long.parseLong(userIdValue);
        } catch (NumberFormatException ex) {
            log.warn("logout parse userId failed, userIdValue={}", userIdValue);
            return Optional.empty();
        }

        redisTemplate.delete(RedisKeys.authToken(token));
        String latestToken = redisTemplate.opsForValue().get(RedisKeys.userToken(userId));
        if (token.equals(latestToken)) {
            redisTemplate.delete(RedisKeys.userToken(userId));
        }

        log.info("logout success, userId={}", userId);
        return Optional.of(userId);
    }

    public Optional<Long> resolveUserId(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        if (token.isEmpty()) {
            return Optional.empty();
        }
        return resolveUserIdFromToken(token);
    }

    public Optional<Long> resolveUserIdFromToken(String token) {
        if (token == null || token.isEmpty()) {
            return Optional.empty();
        }

        String userId = redisTemplate.opsForValue().get(RedisKeys.authToken(token));
        if (userId == null || userId.isEmpty()) {
            return Optional.empty();
        }

        // 验证token是否是用户的最新token
        String latestToken = redisTemplate.opsForValue().get(RedisKeys.userToken(Long.parseLong(userId)));
        if (latestToken == null || !latestToken.equals(token)) {
            return Optional.empty();
        }

        try {
            return Optional.of(Long.parseLong(userId));
        } catch (NumberFormatException ex) {
            log.warn("token parse userId failed, userIdValue={}", userId);
            return Optional.empty();
        }
    }

    public Optional<Long> resolveAdminUserId(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        if (token.isEmpty()) {
            return Optional.empty();
        }
        return resolveAdminUserIdFromToken(token);
    }

    public Optional<Long> resolveAdminUserIdFromToken(String token) {
        if (token == null || token.isEmpty()) {
            return Optional.empty();
        }

        String userId = redisTemplate.opsForValue().get(RedisKeys.adminAuthToken(token));
        if (userId == null || userId.isEmpty()) {
            return Optional.empty();
        }

        String latestToken = redisTemplate.opsForValue().get(RedisKeys.adminUserToken(Long.parseLong(userId)));
        if (latestToken == null || !latestToken.equals(token)) {
            return Optional.empty();
        }

        try {
            return Optional.of(Long.parseLong(userId));
        } catch (NumberFormatException ex) {
            log.warn("admin token parse userId failed, userIdValue={}", userId);
            return Optional.empty();
        }
    }

    public String issueAdminToken(Long userId) {
        String oldToken = redisTemplate.opsForValue().get(RedisKeys.adminUserToken(userId));
        if (oldToken != null) {
            redisTemplate.delete(RedisKeys.adminAuthToken(oldToken));
            log.info("old admin token invalidated, userId={}, oldToken={}", userId, oldToken);
        }

        String newToken = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(RedisKeys.adminAuthToken(newToken), String.valueOf(userId), TOKEN_TTL);
        redisTemplate.opsForValue().set(RedisKeys.adminUserToken(userId), newToken, TOKEN_TTL);
        return newToken;
    }

    public Map<String, Object> sanitize(UserProfile user) {
        Map<String, Object> response = new HashMap<>();
        response.put("id", user.getId());
        response.put("email", user.getEmail());
        response.put("displayName", user.getDisplayName());
        response.put("phone", user.getPhone());
        response.put("avatarUrl", user.getAvatarUrl());
        response.put("status", user.getStatus());
        response.put("lastLoginAt", user.getLastLoginAt());
        response.put("createdAt", user.getCreatedAt());
        response.put("updatedAt", user.getUpdatedAt());
        return response;
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private String normalizeDisplayName(String displayName) {
        return displayName == null ? "" : displayName.trim();
    }

    private String normalizePhone(String phone) {
        return phone == null ? "" : phone.trim();
    }

    private String buildCodeContent(AuthCodeScene scene, String code) {
        return "您的验证码是：" + code + "，5分钟内有效。使用场景：" + authCodeSceneName(scene) + "。";
    }

    private String generateVerifyCode() {
        int value = ThreadLocalRandom.current().nextInt(100000, 1000000);
        return String.valueOf(value);
    }

    private void validateCodeOrThrow(AuthCodeScene scene, String email, String code) {
        String key = RedisKeys.authCode(scene, email);
        String storedCode = redisTemplate.opsForValue().get(key);
        if (storedCode == null || !storedCode.equals(code)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "验证码无效或已过期");
        }
        redisTemplate.delete(key);
    }

    private String issueToken(Long userId) {
        // 获取用户当前的token
        String oldToken = redisTemplate.opsForValue().get(RedisKeys.userToken(userId));
        // 如果存在旧token，删除它
        if (oldToken != null) {
            redisTemplate.delete(RedisKeys.authToken(oldToken));
            log.info("old token invalidated, userId={}, oldToken={}", userId, oldToken);
        }
        
        // 生成新token
        String newToken = UUID.randomUUID().toString().replace("-", "");
        // 保存token到redis
        redisTemplate.opsForValue().set(RedisKeys.authToken(newToken), String.valueOf(userId), TOKEN_TTL);
        // 保存用户的最新token
        redisTemplate.opsForValue().set(RedisKeys.userToken(userId), newToken, TOKEN_TTL);
        
        return newToken;
    }

    private String hash(String rawPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashed) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("当前环境不支持 SHA-256", ex);
        }
    }

    private String authCodeSceneName(AuthCodeScene scene) {
        if (scene == null) {
            return "未知";
        }
        switch (scene) {
            case REGISTER:
                return "注册";
            case LOGIN:
                return "登录";
            case FORGOT_PASSWORD:
                return "找回密码";
            default:
                return scene.name();
        }
    }

    private String extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || authorizationHeader.isEmpty()) {
            return "";
        }
        String prefix = "Bearer ";
        if (!authorizationHeader.startsWith(prefix)) {
            return "";
        }
        return authorizationHeader.substring(prefix.length()).trim();
    }
}
