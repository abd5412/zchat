package com.abd.imserver.auth.service;

import com.abd.imserver.auth.model.AuthCodeScene;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.common.redis.RedisKeys;
import com.abd.imserver.user.model.UserProfile;
import com.abd.imserver.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private JavaMailSender mailSender;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        authService = new AuthService(userRepository, redisTemplate, mailSender, "noreply@test.com");
    }

    @Test
    void sendCodeStoresVerificationCodeAndSendsMail() {
        when(valueOperations.get(any(String.class))).thenReturn(null);

        authService.sendCode(" User@Test.com ", AuthCodeScene.LOGIN, "127.0.0.1");

        verify(valueOperations).set(eq(RedisKeys.authCode(AuthCodeScene.LOGIN, "user@test.com")), any(String.class), eq(Duration.ofMinutes(5)));
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendCodeRejectsWhenIpRateLimitExceeded() {
        when(valueOperations.get(RedisKeys.ipRateLimit("127.0.0.1"))).thenReturn("10");

        BusinessException ex = assertThrows(BusinessException.class, () -> authService.sendCode("user@test.com", AuthCodeScene.LOGIN, "127.0.0.1"));

        assertEquals("请求过于频繁，请稍后再试", ex.getMessage());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void registerCreatesUserAfterValidCode() {
        when(valueOperations.get(RedisKeys.authCode(AuthCodeScene.REGISTER, "user@test.com"))).thenReturn("123456");
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.empty());
        when(userRepository.create(eq("user@test.com"), any(String.class), eq("Nick"), eq("138"))).thenReturn(9L);

        Map<String, Object> result = authService.register("user@test.com", "pwd", " Nick ", " 138 ", "123456");

        assertEquals(9L, result.get("userId"));
        verify(redisTemplate).delete(RedisKeys.authCode(AuthCodeScene.REGISTER, "user@test.com"));
    }

    @Test
    void logoutReturnsEmptyWhenTokenMissing() {
        assertFalse(authService.logout("").isPresent());
    }

    @Test
    void resolveUserIdFromTokenRequiresLatestTokenMatch() {
        when(valueOperations.get(RedisKeys.authToken("token-a"))).thenReturn("5");
        when(valueOperations.get(RedisKeys.userToken(5L))).thenReturn("token-a");

        assertEquals(Long.valueOf(5L), authService.resolveUserIdFromToken("token-a").get());
    }

    @Test
    void resolveUserIdFromTokenReturnsEmptyForStaleToken() {
        when(valueOperations.get(RedisKeys.authToken("token-a"))).thenReturn("5");
        when(valueOperations.get(RedisKeys.userToken(5L))).thenReturn("token-b");

        assertFalse(authService.resolveUserIdFromToken("token-a").isPresent());
    }

    @Test
    void forgotPasswordRejectsUnknownEmail() {
        when(valueOperations.get(RedisKeys.authCode(AuthCodeScene.FORGOT_PASSWORD, "user@test.com"))).thenReturn("123456");
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> authService.forgotPassword("user@test.com", "123456", "newpwd"));

        assertEquals("邮箱未注册", ex.getMessage());
    }

    @Test
    void loginRejectsDisabledUser() {
        UserProfile user = new UserProfile(1L, "user@test.com", sha256("pwd"), "User", "", "", (short) 0, null, null, null);
        when(valueOperations.get(RedisKeys.authCode(AuthCodeScene.LOGIN, "user@test.com"))).thenReturn("123456");
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));

        BusinessException ex = assertThrows(BusinessException.class, () -> authService.login("user@test.com", "pwd", "123456"));

        assertEquals("用户已被禁用", ex.getMessage());
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashed) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
