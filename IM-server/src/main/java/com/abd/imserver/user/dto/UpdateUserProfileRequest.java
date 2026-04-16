package com.abd.imserver.user.dto;

import javax.validation.constraints.Size;

public class UpdateUserProfileRequest {
    @Size(max = 60, message = "昵称不能超过60个字符")
    private String displayName;
    
    @Size(max = 20, message = "手机号不能超过20个字符")
    private String phone;
    
    @Size(max = 255, message = "头像地址不能超过255个字符")
    private String avatarUrl;

    public UpdateUserProfileRequest() {
    }

    public UpdateUserProfileRequest(String displayName, String phone, String avatarUrl) {
        this.displayName = displayName;
        this.phone = phone;
        this.avatarUrl = avatarUrl;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
}
