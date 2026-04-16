package com.abd.imserver.auth.interceptor;

import com.abd.imserver.auth.context.CurrentUser;
import com.abd.imserver.auth.context.UserContext;
import com.abd.imserver.auth.service.AuthService;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.im.OnlineUserManager;
import com.abd.imserver.user.repository.UserRepository;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuthInterceptor.class);
    private final AuthService authService;
    private final UserRepository userRepository;
    private final OnlineUserManager onlineUserManager;

    public AuthInterceptor(AuthService authService, UserRepository userRepository, OnlineUserManager onlineUserManager) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.onlineUserManager = onlineUserManager;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // Let CORS preflight requests pass through without auth.
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return true;
        }

        String authorization = request.getHeader("Authorization");
        Long userId = authService.resolveUserId(authorization)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "未登录或登录已失效"));

        com.abd.imserver.user.model.UserProfile user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "未登录或登录已失效"));

        String source = onlineUserManager.resolveSource(
                request.getHeader("X-Client-Source"),
                request.getHeader("User-Agent")
        );
        onlineUserManager.markUserActive(userId, source);

        UserContext.set(new CurrentUser(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getPhone(),
                user.getAvatarUrl(),
                user.getStatus()
        ));
        log.debug("auth success, path={}, userId={}", request.getRequestURI(), user.getId());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
