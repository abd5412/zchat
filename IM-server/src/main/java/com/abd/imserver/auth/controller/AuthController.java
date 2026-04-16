package com.abd.imserver.auth.controller;

import com.abd.imserver.auth.dto.ForgotPasswordRequest;
import com.abd.imserver.auth.dto.LoginRequest;
import com.abd.imserver.auth.dto.RegisterRequest;
import com.abd.imserver.auth.dto.SendCodeRequest;
import com.abd.imserver.auth.service.AuthService;
import com.abd.imserver.im.OnlineUserManager;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final OnlineUserManager onlineUserManager;

    public AuthController(AuthService authService, OnlineUserManager onlineUserManager) {
        this.authService = authService;
        this.onlineUserManager = onlineUserManager;
    }

    @PostMapping("/send-code")
    public Map<String, Object> sendCode(@Valid @RequestBody SendCodeRequest request, HttpServletRequest httpRequest) {
        String clientIp = getClientIp(httpRequest);
        authService.sendCode(request.getEmail(), request.getScene(), clientIp);
        Map<String, Object> response = new HashMap<>();
        response.put("message", "验证码发送成功");
        return response;
    }

    /**
     * 获取客户端真实IP地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 如果是多个IP，取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest request) {
        Map<String, Object> body = authService.register(
                request.getEmail(),
                request.getPassword(),
                request.getDisplayName(),
                request.getPhone(),
                request.getCode()
        );
        return ResponseEntity.ok(body);
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        Map<String, Object> body = authService.login(request.getEmail(), request.getPassword(), request.getCode());
        Long userId = extractUserId(body.get("user"));
        if (userId != null) {
            String source = onlineUserManager.resolveSource(
                    httpRequest.getHeader("X-Client-Source"),
                    httpRequest.getHeader("User-Agent")
            );
            onlineUserManager.markUserActive(userId, source);
        }
        return withTokenHeader(body);
    }

    @PostMapping("/forgot-password")
    public Map<String, Object> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return authService.forgotPassword(request.getEmail(), request.getCode(), request.getPassword());
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpServletRequest httpRequest) {
        authService.logout(httpRequest.getHeader(HttpHeaders.AUTHORIZATION))
                .ifPresent(onlineUserManager::forceOffline);
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("message", "退出登录成功");
        return body;
    }

    private ResponseEntity<Map<String, Object>> withTokenHeader(Map<String, Object> body) {
        Object token = body.get("token");
        if (token == null) {
            return ResponseEntity.ok(body);
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .body(body);
    }

    private Long extractUserId(Object userObj) {
        if (!(userObj instanceof Map)) {
            return null;
        }
        Object userIdObj = ((Map<?, ?>) userObj).get("id");
        if (!(userIdObj instanceof Number)) {
            return null;
        }
        return ((Number) userIdObj).longValue();
    }
}
