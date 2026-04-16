package com.abd.imserver.auth.context;

import com.abd.imserver.common.BusinessException;
import org.springframework.http.HttpStatus;

public final class UserContext {

    private static final ThreadLocal<CurrentUser> CURRENT_USER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(CurrentUser user) {
        CURRENT_USER.set(user);
    }

    public static CurrentUser get() {
        CurrentUser currentUser = CURRENT_USER.get();
        if (currentUser == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "未登录或登录已失效");
        }
        return currentUser;
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}
