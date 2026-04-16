package com.abd.imserver.admin.controller;

import com.abd.imserver.admin.dto.AdminLoginRequest;
import com.abd.imserver.admin.service.AdminAuthService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/admin/auth")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    public AdminAuthController(AdminAuthService adminAuthService) {
        this.adminAuthService = adminAuthService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody AdminLoginRequest request) {
        Map<String, Object> body = adminAuthService.login(request.getEmail(), request.getPassword());
        return withTokenHeader(body);
    }

    private ResponseEntity<Map<String, Object>> withTokenHeader(Map<String, Object> body) {
        Object token = body.get("token");
        if (token == null) {
            return ResponseEntity.ok(body);
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .body(body);
    }
}
