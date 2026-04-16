package com.abd.imserver.auth.context;

public class CurrentUser {
    private final Long id;
    private final String email;
    private final String displayName;
    private final String phone;
    private final String avatarUrl;
    private final Short status;

    public CurrentUser(Long id, String email, String displayName, String phone, String avatarUrl, Short status) {
        this.id = id;
        this.email = email;
        this.displayName = displayName;
        this.phone = phone;
        this.avatarUrl = avatarUrl;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPhone() {
        return phone;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public Short getStatus() {
        return status;
    }
}
