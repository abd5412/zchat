package com.abd.imserver.admin.service;

import com.abd.imserver.admin.model.AdminAccount;
import com.abd.imserver.admin.repository.AdminRepository;
import com.abd.imserver.auth.service.AuthService;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.user.model.UserProfile;
import com.abd.imserver.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AdminRepository adminRepository;

    @Mock
    private AuthService authService;

    @Test
    void loginReturnsTokenAndAdminProfile() throws Exception {
        AdminAuthService service = new AdminAuthService(userRepository, adminRepository, authService);
        UserProfile user = new UserProfile(1L, "admin@test.com", sha256("123456"), "Admin", "138", "avatar", (short) 1, null, null, null);
        AdminAccount admin = new AdminAccount(9L, 1L, (short) 2, (short) 1, OffsetDateTime.now(), OffsetDateTime.now(), OffsetDateTime.now());
        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(user));
        when(adminRepository.findActiveByUserId(1L)).thenReturn(Optional.of(admin));
        when(authService.issueAdminToken(1L)).thenReturn("token-1");

        Map<String, Object> result = service.login(" Admin@Test.com ", "123456");

        assertEquals("token-1", result.get("token"));
        Map adminInfo = (Map) result.get("admin");
        assertEquals(9L, adminInfo.get("adminId"));
        assertEquals(Short.valueOf((short) 2), adminInfo.get("role"));
        verify(adminRepository).updateLastLoginAt(1L);
    }

    @Test
    void loginRejectsDisabledUser() throws Exception {
        AdminAuthService service = new AdminAuthService(userRepository, adminRepository, authService);
        UserProfile user = new UserProfile(1L, "admin@test.com", sha256("123456"), "Admin", "138", "avatar", (short) 0, null, null, null);
        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(user));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.login("admin@test.com", "123456"));

        assertEquals("用户已被禁用", ex.getMessage());
    }

    @Test
    void loginRejectsNonAdminUser() throws Exception {
        AdminAuthService service = new AdminAuthService(userRepository, adminRepository, authService);
        UserProfile user = new UserProfile(1L, "admin@test.com", sha256("123456"), "Admin", "138", "avatar", (short) 1, null, null, null);
        when(userRepository.findByEmail("admin@test.com")).thenReturn(Optional.of(user));
        when(adminRepository.findActiveByUserId(1L)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.login("admin@test.com", "123456"));

        assertEquals("需要管理员权限", ex.getMessage());
    }

    private String sha256(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : hashed) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
