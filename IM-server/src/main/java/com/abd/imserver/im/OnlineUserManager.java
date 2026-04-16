package com.abd.imserver.im;

import com.abd.imserver.common.redis.RedisKeys;
import io.netty.channel.ChannelHandlerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class OnlineUserManager {

    private static final String SOURCE_WEB = "Web";
    private static final String SOURCE_ANDROID = "Android";
    private static final String SOURCE_IOS = "iOS";
    private static final String SOURCE_DESKTOP = "Desktop";
    private static final long HEARTBEAT_EXPIRE_MILLIS = 10 * 60 * 1000L;
    private static final Duration PEAK_METRIC_TTL = Duration.ofDays(8); // 保留近七日
    private static final Duration ONLINE_USER_SET_TTL = Duration.ofDays(8); // 保留近七日
    private static final Duration NEW_USER_SET_TTL = Duration.ofDays(2); // 仅保留当日统计
    private static final DateTimeFormatter DAY_KEY_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    private final StringRedisTemplate redisTemplate;

    // 用户ID -> ChannelHandlerContext（仅用于实时推送）
    private final Map<Long, ChannelHandlerContext> userChannels = new ConcurrentHashMap<Long, ChannelHandlerContext>();

    // 用户ID -> 最近活跃时间戳（HTTP登录/请求刷新）
    private final Map<Long, Long> userLastActiveAt = new ConcurrentHashMap<Long, Long>();

    // 用户ID -> 在线状态 (1: 在线, 0: 离线)
    private final Map<Long, Integer> userStatus = new ConcurrentHashMap<Long, Integer>();

    // 用户ID -> 在线来源
    private final Map<Long, String> userSources = new ConcurrentHashMap<Long, String>();

    private LocalDate peakDate = LocalDate.now();
    private int peakOnlineUsersToday = 0;
    private boolean peakInitialized = false;

    public OnlineUserManager(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 添加在线用户
     */
    public void addOnlineUser(Long userId, ChannelHandlerContext ctx) {
        addOnlineUser(userId, ctx, SOURCE_WEB);
    }

    /**
     * 添加在线用户（带来源）
     */
    public synchronized void addOnlineUser(Long userId, ChannelHandlerContext ctx, String source) {
        if (userId == null || ctx == null) {
            return;
        }
        userChannels.put(userId, ctx);
        markUserActive(userId, source);
        log.info("User {} is now online, source={}", userId, userSources.get(userId));
    }

    /**
     * 标记用户活跃（用于HTTP登录和鉴权请求）
     */
    public synchronized void markUserActive(Long userId, String source) {
        if (userId == null) {
            return;
        }

        long now = System.currentTimeMillis();
        String normalizedSource = normalizeSource(source);
        userLastActiveAt.put(userId, now);
        userStatus.put(userId, 1);
        userSources.put(userId, normalizedSource);
        recordDailyUserMetrics(userId);
        refreshPeakIfNeeded(now);
    }

    /**
     * 基于客户端来源头和User-Agent解析来源
     */
    public String resolveSource(String clientSource, String userAgent) {
        String rawClientSource = clientSource == null ? "" : clientSource.trim();
        if (SOURCE_WEB.equalsIgnoreCase(rawClientSource)
                || SOURCE_ANDROID.equalsIgnoreCase(rawClientSource)
                || SOURCE_IOS.equalsIgnoreCase(rawClientSource)
                || SOURCE_DESKTOP.equalsIgnoreCase(rawClientSource)) {
            return normalizeSource(rawClientSource);
        }
        return detectSourceByUserAgent(userAgent);
    }

    /**
     * 移除在线用户
     */
    public synchronized void removeOnlineUser(Long userId) {
        if (userId == null) {
            return;
        }

        userChannels.remove(userId);
        long now = System.currentTimeMillis();
        if (!isActiveByHeartbeat(userId, now)) {
            userLastActiveAt.remove(userId);
            userSources.remove(userId);
        }
        userStatus.put(userId, isEffectivelyOnline(userId, now) ? 1 : 0);
        refreshPeakIfNeeded(now);
        log.info("User {} is now offline", userId);
    }

    /**
     * 强制用户下线（退出登录使用）
     */
    public synchronized void forceOffline(Long userId) {
        if (userId == null) {
            return;
        }

        ChannelHandlerContext ctx = userChannels.remove(userId);
        if (ctx != null) {
            try {
                ctx.close();
            } catch (Exception ex) {
                log.warn("Failed to close channel when force offline, userId={}", userId, ex);
            }
        }

        userLastActiveAt.remove(userId);
        userSources.remove(userId);
        userStatus.put(userId, 0);
        refreshPeakIfNeeded(System.currentTimeMillis());
        log.info("User {} is force offline", userId);
    }

    /**
     * 移除在线用户（通过ChannelHandlerContext）
     */
    public synchronized void removeOnlineUser(ChannelHandlerContext ctx) {
        if (ctx == null) {
            return;
        }
        for (Map.Entry<Long, ChannelHandlerContext> entry : userChannels.entrySet()) {
            if (entry.getValue().equals(ctx)) {
                removeOnlineUser(entry.getKey());
                break;
            }
        }
    }

    /**
     * 获取用户的ChannelHandlerContext
     */
    public ChannelHandlerContext getChannelContext(Long userId) {
        return userChannels.get(userId);
    }

    /**
     * 检查用户是否在线（WebSocket在线 或 最近活跃）
     */
    public synchronized boolean isUserOnline(Long userId) {
        long now = System.currentTimeMillis();
        cleanupExpiredHeartbeatUsers(now);
        return isEffectivelyOnline(userId, now);
    }

    /**
     * 获取用户状态
     */
    public synchronized int getUserStatus(Long userId) {
        return isUserOnline(userId) ? 1 : 0;
    }

    /**
     * 获取WebSocket在线用户ID（仅用于实时推送）
     */
    public Set<Long> getOnlineUserIds() {
        return userChannels.keySet();
    }

    /**
     * 获取当前在线人数（WebSocket在线 + 最近活跃，按userId去重）
     */
    public synchronized int getCurrentOnlineCount() {
        long now = System.currentTimeMillis();
        refreshPeakIfNeeded(now);
        return collectEffectiveOnlineUsers(now).size();
    }

    /**
     * 获取今日峰值在线人数（持久化在Redis，重启不丢）
     */
    public synchronized int getPeakOnlineUsersToday() {
        refreshPeakIfNeeded(System.currentTimeMillis());
        return peakOnlineUsersToday;
    }

    /**
     * 获取今日新增人数（按userId去重，Redis仅保留当日）
     */
    public long getNewUsersTodayCount() {
        String key = RedisKeys.dashboardDailyNewUsers(dayKey(LocalDate.now()));
        try {
            Long count = redisTemplate.opsForSet().size(key);
            return count == null ? 0L : count;
        } catch (Exception ex) {
            log.warn("read new users today from redis failed, key={}", key, ex);
            return 0L;
        }
    }

    /**
     * 获取在线来源统计（返回每个来源的在线人数）
     */
    public synchronized Map<String, Integer> getOnlineSourceCounts() {
        long now = System.currentTimeMillis();
        refreshPeakIfNeeded(now);
        Map<String, Integer> result = new LinkedHashMap<String, Integer>();
        result.put(SOURCE_WEB, 0);
        result.put(SOURCE_ANDROID, 0);
        result.put(SOURCE_IOS, 0);
        result.put(SOURCE_DESKTOP, 0);

        Set<Long> onlineUsers = collectEffectiveOnlineUsers(now);
        for (Long userId : onlineUsers) {
            String source = normalizeSource(userSources.get(userId));
            result.put(source, result.get(source) + 1);
        }
        return result;
    }

    private void refreshPeakIfNeeded(long now) {
        LocalDate today = LocalDate.now();
        if (!peakInitialized || !today.equals(peakDate)) {
            peakDate = today;
            peakOnlineUsersToday = readDailyPeakFromRedis(today);
            peakInitialized = true;
        }

        int currentOnline = collectEffectiveOnlineUsers(now).size();
        if (currentOnline > peakOnlineUsersToday) {
            peakOnlineUsersToday = currentOnline;
            writeDailyPeakToRedis(today, currentOnline);
        }
    }

    private void recordDailyUserMetrics(Long userId) {
        String userIdValue = String.valueOf(userId);
        String day = dayKey(LocalDate.now());
        String onlineUsersKey = RedisKeys.dashboardDailyOnlineUsers(day);
        String newUsersKey = RedisKeys.dashboardDailyNewUsers(day);

        try {
            redisTemplate.opsForSet().add(onlineUsersKey, userIdValue);
            redisTemplate.expire(onlineUsersKey, ONLINE_USER_SET_TTL);

            redisTemplate.opsForSet().add(newUsersKey, userIdValue);
            redisTemplate.expire(newUsersKey, NEW_USER_SET_TTL);
        } catch (Exception ex) {
            log.warn("record daily user metrics failed, userId={}, day={}", userId, day, ex);
        }
    }

    private int readDailyPeakFromRedis(LocalDate date) {
        String key = RedisKeys.dashboardDailyPeakOnline(dayKey(date));
        try {
            String value = redisTemplate.opsForValue().get(key);
            if (value == null || value.isEmpty()) {
                return 0;
            }
            return Integer.parseInt(value);
        } catch (Exception ex) {
            log.warn("read daily peak from redis failed, key={}", key, ex);
            return 0;
        }
    }

    private void writeDailyPeakToRedis(LocalDate date, int peak) {
        String key = RedisKeys.dashboardDailyPeakOnline(dayKey(date));
        try {
            redisTemplate.opsForValue().set(key, String.valueOf(peak));
            redisTemplate.expire(key, PEAK_METRIC_TTL);
        } catch (Exception ex) {
            log.warn("write daily peak to redis failed, key={}, peak={}", key, peak, ex);
        }
    }

    private Set<Long> collectEffectiveOnlineUsers(long now) {
        cleanupExpiredHeartbeatUsers(now);
        Set<Long> users = new LinkedHashSet<Long>();
        users.addAll(userChannels.keySet());

        for (Map.Entry<Long, Long> entry : userLastActiveAt.entrySet()) {
            Long userId = entry.getKey();
            if (isActiveByHeartbeat(userId, now)) {
                users.add(userId);
            }
        }
        return users;
    }

    private void cleanupExpiredHeartbeatUsers(long now) {
        List<Long> expiredUsers = new ArrayList<Long>();
        for (Map.Entry<Long, Long> entry : userLastActiveAt.entrySet()) {
            Long userId = entry.getKey();
            if (!userChannels.containsKey(userId) && (now - entry.getValue() > HEARTBEAT_EXPIRE_MILLIS)) {
                expiredUsers.add(userId);
            }
        }

        for (Long userId : expiredUsers) {
            userLastActiveAt.remove(userId);
            userSources.remove(userId);
            userStatus.put(userId, 0);
        }
    }

    private boolean isEffectivelyOnline(Long userId, long now) {
        if (userId == null) {
            return false;
        }
        return userChannels.containsKey(userId) || isActiveByHeartbeat(userId, now);
    }

    private boolean isActiveByHeartbeat(Long userId, long now) {
        Long lastActive = userLastActiveAt.get(userId);
        return lastActive != null && now - lastActive <= HEARTBEAT_EXPIRE_MILLIS;
    }

    private String detectSourceByUserAgent(String userAgent) {
        if (userAgent == null || userAgent.trim().isEmpty()) {
            return SOURCE_WEB;
        }

        String ua = userAgent.toLowerCase(Locale.ROOT);
        if (ua.contains("android")) {
            return SOURCE_ANDROID;
        }
        if (ua.contains("iphone") || ua.contains("ipad") || ua.contains("ios")) {
            return SOURCE_IOS;
        }
        if (ua.contains("windows") || ua.contains("macintosh") || ua.contains("linux") || ua.contains("x11")) {
            return SOURCE_DESKTOP;
        }
        return SOURCE_WEB;
    }

    private String normalizeSource(String source) {
        if (source == null || source.trim().isEmpty()) {
            return SOURCE_WEB;
        }
        if (SOURCE_ANDROID.equalsIgnoreCase(source)) {
            return SOURCE_ANDROID;
        }
        if (SOURCE_IOS.equalsIgnoreCase(source)) {
            return SOURCE_IOS;
        }
        if (SOURCE_DESKTOP.equalsIgnoreCase(source)) {
            return SOURCE_DESKTOP;
        }
        return SOURCE_WEB;
    }

    private String dayKey(LocalDate date) {
        return date.format(DAY_KEY_FORMATTER);
    }
}
