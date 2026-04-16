package com.abd.imserver.admin.context;

import com.abd.imserver.common.BusinessException;
import org.springframework.http.HttpStatus;

public final class AdminContext {

    private static final ThreadLocal<CurrentAdmin> CURRENT_ADMIN = new ThreadLocal<CurrentAdmin>();

    private AdminContext() {
    }

    public static void set(CurrentAdmin admin) {
        CURRENT_ADMIN.set(admin);
    }

    public static CurrentAdmin get() {
        CurrentAdmin currentAdmin = CURRENT_ADMIN.get();
        if (currentAdmin == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "管理员未登录或登录已失效");
        }
        return currentAdmin;
    }

    public static void clear() {
        CURRENT_ADMIN.remove();
    }
}
