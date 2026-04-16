package com.abd.imserver.friend.model;

import java.time.OffsetDateTime;

public class FriendRequest {
    private Long id;
    private Long fromUserId;
    private Long toUserId;
    private String message;
    private Short status; // 0:待处理 1:已同意 2:已拒绝
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    
    // 申请人信息
    private String fromUserEmail;
    private String fromUserDisplayName;
    private String fromUserAvatarUrl;
    
    // 被申请人信息
    private String toUserEmail;
    private String toUserDisplayName;
    private String toUserAvatarUrl;
    
    public FriendRequest() {}
    
    public FriendRequest(Long id, Long fromUserId, Long toUserId, String message, 
                        Short status, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.message = message;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
    
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Long getFromUserId() { return fromUserId; }
    public void setFromUserId(Long fromUserId) { this.fromUserId = fromUserId; }
    
    public Long getToUserId() { return toUserId; }
    public void setToUserId(Long toUserId) { this.toUserId = toUserId; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    
    public Short getStatus() { return status; }
    public void setStatus(Short status) { this.status = status; }
    
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public String getFromUserEmail() { return fromUserEmail; }
    public void setFromUserEmail(String fromUserEmail) { this.fromUserEmail = fromUserEmail; }
    
    public String getFromUserDisplayName() { return fromUserDisplayName; }
    public void setFromUserDisplayName(String fromUserDisplayName) { this.fromUserDisplayName = fromUserDisplayName; }
    
    public String getFromUserAvatarUrl() { return fromUserAvatarUrl; }
    public void setFromUserAvatarUrl(String fromUserAvatarUrl) { this.fromUserAvatarUrl = fromUserAvatarUrl; }
    
    public String getToUserEmail() { return toUserEmail; }
    public void setToUserEmail(String toUserEmail) { this.toUserEmail = toUserEmail; }
    
    public String getToUserDisplayName() { return toUserDisplayName; }
    public void setToUserDisplayName(String toUserDisplayName) { this.toUserDisplayName = toUserDisplayName; }
    
    public String getToUserAvatarUrl() { return toUserAvatarUrl; }
    public void setToUserAvatarUrl(String toUserAvatarUrl) { this.toUserAvatarUrl = toUserAvatarUrl; }
}
