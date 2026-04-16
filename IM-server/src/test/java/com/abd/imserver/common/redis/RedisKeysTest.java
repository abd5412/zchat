package com.abd.imserver.common.redis;

import com.abd.imserver.auth.model.AuthCodeScene;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RedisKeysTest {

    @Test
    void shouldBuildExpectedRedisKeys() {
        assertEquals("im:auth:token:abc", RedisKeys.authToken("abc"));
        assertEquals("im:admin:auth:token:abc", RedisKeys.adminAuthToken("abc"));
        assertEquals("im:auth:code:LOGIN:user@test.com", RedisKeys.authCode(AuthCodeScene.LOGIN, "user@test.com"));
        assertEquals("im:user:token:1", RedisKeys.userToken(1L));
        assertEquals("im:admin:user:token:1", RedisKeys.adminUserToken(1L));
        assertEquals("im:rate:limit:ip:127.0.0.1", RedisKeys.ipRateLimit("127.0.0.1"));
        assertEquals("im:rate:limit:email:user@test.com", RedisKeys.emailRateLimit("user@test.com"));
        assertEquals("im:rate:limit:global", RedisKeys.globalRateLimit());
    }
}
