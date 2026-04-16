package com.abd.imserver.admin.interceptor;

import com.abd.imserver.admin.context.AdminContext;
import com.abd.imserver.admin.context.CurrentAdmin;
import com.abd.imserver.admin.model.AdminAccount;
import com.abd.imserver.admin.repository.AdminRepository;
import com.abd.imserver.auth.service.AuthService;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.user.model.UserProfile;
import com.abd.imserver.user.repository.UserRepository;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final AdminRepository adminRepository;

    public AdminAuthInterceptor(AuthService authService, UserRepository userRepository, AdminRepository adminRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.adminRepository = adminRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return true;
        }

        String authorization = request.getHeader("Authorization");
        Long userId = authService.resolveAdminUserId(authorization)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "管理员未登录或登录已失效"));

        UserProfile user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "管理员未登录或登录已失效"));

        AdminAccount admin = adminRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.FORBIDDEN, "需要管理员权限"));

        AdminContext.set(new CurrentAdmin(
                admin.getId(),
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                admin.getRole()
        ));

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AdminContext.clear();
    }
}
