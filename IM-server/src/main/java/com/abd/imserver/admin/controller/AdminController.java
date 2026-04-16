package com.abd.imserver.admin.controller;

import com.abd.imserver.admin.context.AdminContext;
import com.abd.imserver.admin.dto.UpdateAdminRoleRequest;
import com.abd.imserver.admin.dto.UpdateUserStatusRequest;
import com.abd.imserver.admin.service.AdminService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return adminService.getDashboard();
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("admin", AdminContext.get());
        return body;
    }

    @GetMapping("/users")
    public Map<String, Object> users(@RequestParam(value = "keyword", required = false) String keyword) {
        List<Map<String, Object>> users = adminService.listUsers(keyword);
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("items", users);
        return body;
    }

    @PutMapping("/users/{userId}/status")
    public Map<String, Object> updateUserStatus(
            @PathVariable("userId") Long userId,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        adminService.updateUserStatus(userId, request.getStatus());
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("message", "ok");
        return body;
    }

    @PutMapping("/users/{userId}/admin")
    public Map<String, Object> updateAdminRole(
            @PathVariable("userId") Long userId,
            @Valid @RequestBody UpdateAdminRoleRequest request
    ) {
        adminService.updateAdminRole(
                userId,
                request.getIsAdmin() != null && request.getIsAdmin(),
                request.getRole(),
                AdminContext.get().getUserId()
        );
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("message", "ok");
        return body;
    }
}
