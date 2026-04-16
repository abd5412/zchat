package com.abd.imserver.user.controller;

import com.abd.imserver.auth.context.UserContext;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.user.dto.UpdateUserProfileRequest;
import com.abd.imserver.user.repository.UserRepository;
import javax.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    public Map<String, Object> getMyProfile() {
        com.abd.imserver.auth.context.CurrentUser currentUser = UserContext.get();

        com.abd.imserver.user.model.UserProfile user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "用户不存在"));

        Map<String, Object> response = new HashMap<>();
        response.put("id", user.getId());
        response.put("email", user.getEmail());
        response.put("displayName", user.getDisplayName());
        response.put("phone", user.getPhone());
        response.put("avatarUrl", user.getAvatarUrl());
        response.put("status", user.getStatus());
        response.put("lastLoginAt", user.getLastLoginAt());
        response.put("createdAt", user.getCreatedAt());
        response.put("updatedAt", user.getUpdatedAt());
        return response;
    }

    @PutMapping("/me")
    public Map<String, Object> updateMyProfile(
            @Valid @RequestBody UpdateUserProfileRequest request
    ) {
        com.abd.imserver.auth.context.CurrentUser currentUser = UserContext.get();

        userRepository.updateProfile(currentUser.getId(), request.getDisplayName(), request.getPhone(), request.getAvatarUrl());
        com.abd.imserver.user.model.UserProfile user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "用户不存在"));

        Map<String, Object> response = new HashMap<>();
        response.put("id", user.getId());
        response.put("email", user.getEmail());
        response.put("displayName", user.getDisplayName());
        response.put("phone", user.getPhone());
        response.put("avatarUrl", user.getAvatarUrl());
        response.put("status", user.getStatus());
        response.put("lastLoginAt", user.getLastLoginAt());
        response.put("createdAt", user.getCreatedAt());
        response.put("updatedAt", user.getUpdatedAt());
        return response;
    }
}
