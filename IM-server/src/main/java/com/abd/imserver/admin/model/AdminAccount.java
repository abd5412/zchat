package com.abd.imserver.admin.model;

import java.time.OffsetDateTime;

public class AdminAccount {
    private final Long id;
    private final Long userId;
    private final Short role;
    private final Short status;
    private final OffsetDateTime lastLoginAt;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;

    public AdminAccount(Long id, Long userId, Short role, Short status, OffsetDateTime lastLoginAt,
                        OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.userId = userId;
        this.role = role;
        this.status = status;
        this.lastLoginAt = lastLoginAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Short getRole() {
        return role;
    }

    public Short getStatus() {
        return status;
    }

    public OffsetDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
