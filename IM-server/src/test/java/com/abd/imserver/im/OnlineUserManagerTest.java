package com.abd.imserver.im;

import io.netty.channel.ChannelHandlerContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class OnlineUserManagerTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @Mock
    private SetOperations<String, String> setOperations;
    @Mock
    private ChannelHandlerContext ctx;

    private OnlineUserManager manager;

    @BeforeEach
    void setUp() {
        manager = new OnlineUserManager(redisTemplate);
    }

    @Test
    void resolveSourceUsesClientHeaderFirst() {
        assertEquals("Android", manager.resolveSource("android", "Mozilla/5.0"));
    }

    @Test
    void markUserActiveUpdatesStatusAndMetrics() {
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        manager.markUserActive(1L, "ios");

        assertTrue(manager.isUserOnline(1L));
        assertEquals(1, manager.getUserStatus(1L));
        verify(setOperations, times(2)).add(any(String.class), eq("1"));
    }

    @Test
    void addOnlineUserTracksSourceCounts() {
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        manager.addOnlineUser(1L, ctx, "Desktop");

        Map<String, Integer> counts = manager.getOnlineSourceCounts();

        assertEquals(Integer.valueOf(1), counts.get("Desktop"));
    }
}
