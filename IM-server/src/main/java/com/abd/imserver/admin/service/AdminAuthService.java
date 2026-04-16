package com.abd.imserver.admin.service;

import com.abd.imserver.admin.model.AdminAccount;
import com.abd.imserver.admin.repository.AdminRepository;
import com.abd.imserver.auth.service.AuthService;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.user.model.UserProfile;
import com.abd.imserver.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;

@Service
public class AdminAuthService {

    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final AuthService authService;

    public AdminAuthService(UserRepository userRepository, AdminRepository adminRepository, AuthService authService) {
        this.userRepository = userRepository;
        this.adminRepository = adminRepository;
        this.authService = authService;
    }

    public Map<String, Object> login(String email, String rawPassword) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        UserProfile user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "邮箱或密码错误"));

        if (!hash(rawPassword).equals(user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "邮箱或密码错误");
        }

        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "用户已被禁用");
        }

        AdminAccount admin = adminRepository.findActiveByUserId(user.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.FORBIDDEN, "需要管理员权限"));

        String token = authService.issueAdminToken(user.getId());
        adminRepository.updateLastLoginAt(user.getId());

        Map<String, Object> body = new HashMap<String, Object>();
        body.put("token", token);

        Map<String, Object> adminInfo = new HashMap<String, Object>();
        adminInfo.put("adminId", admin.getId());
        adminInfo.put("userId", user.getId());
        adminInfo.put("email", user.getEmail());
        adminInfo.put("displayName", user.getDisplayName());
        adminInfo.put("role", admin.getRole());
        body.put("admin", adminInfo);
        return body;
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
}
