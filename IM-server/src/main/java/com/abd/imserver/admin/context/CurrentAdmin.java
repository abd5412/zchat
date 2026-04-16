package com.abd.imserver.admin.context;

public class CurrentAdmin {
    private final Long adminId;
    private final Long userId;
    private final String email;
    private final String displayName;
    private final Short role;

    public CurrentAdmin(Long adminId, Long userId, String email, String displayName, Short role) {
        this.adminId = adminId;
        this.userId = userId;
        this.email = email;
        this.displayName = displayName;
        this.role = role;
    }

    public Long getAdminId() {
        return adminId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Short getRole() {
        return role;
    }
}
