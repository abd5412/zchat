package com.abd.imserver.common.redis;

import com.abd.imserver.auth.model.AuthCodeScene;

public final class RedisKeys {

    private static final String AUTH_TOKEN_PREFIX = "im:auth:token:";
    private static final String ADMIN_AUTH_TOKEN_PREFIX = "im:admin:auth:token:";
    private static final String AUTH_CODE_PREFIX = "im:auth:code:";
    private static final String USER_TOKEN_PREFIX = "im:user:token:";
    private static final String ADMIN_USER_TOKEN_PREFIX = "im:admin:user:token:";
    private static final String RATE_LIMIT_PREFIX = "im:rate:limit:";
    private static final String DASHBOARD_PREFIX = "im:dashboard:";

    private RedisKeys() {
    }

    public static String authToken(String token) {
        return AUTH_TOKEN_PREFIX + token;
    }

    public static String adminAuthToken(String token) {
        return ADMIN_AUTH_TOKEN_PREFIX + token;
    }

    public static String authCode(AuthCodeScene scene, String email) {
        return AUTH_CODE_PREFIX + scene.name() + ":" + email;
    }

    public static String userToken(Long userId) {
        return USER_TOKEN_PREFIX + userId;
    }

    public static String adminUserToken(Long userId) {
        return ADMIN_USER_TOKEN_PREFIX + userId;
    }

    // 频率限制相关key
    public static String ipRateLimit(String ip) {
        return RATE_LIMIT_PREFIX + "ip:" + ip;
    }

    public static String emailRateLimit(String email) {
        return RATE_LIMIT_PREFIX + "email:" + email;
    }

    public static String globalRateLimit() {
        return RATE_LIMIT_PREFIX + "global";
    }

    public static String dashboardDailyPeakOnline(String day) {
        return DASHBOARD_PREFIX + "peak_online:" + day;
    }

    public static String dashboardDailyOnlineUsers(String day) {
        return DASHBOARD_PREFIX + "online_users:" + day;
    }

    public static String dashboardDailyNewUsers(String day) {
        return DASHBOARD_PREFIX + "new_users:" + day;
    }
}
