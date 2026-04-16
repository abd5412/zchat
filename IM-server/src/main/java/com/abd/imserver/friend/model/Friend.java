package com.abd.imserver.friend.model;

import java.time.OffsetDateTime;

public class Friend {
    private Long id;
    private Long userId;
    private Long friendId;
    private String remark;
    private OffsetDateTime createdAt;
    
    // 好友用户信息
    private String friendEmail;
    private String friendDisplayName;
    private String friendAvatarUrl;
    private Short friendStatus;
    
    public Friend() {}
    
    public Friend(Long id, Long userId, Long friendId, String remark, OffsetDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.friendId = friendId;
        this.remark = remark;
        this.createdAt = createdAt;
    }
    
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    
    public Long getFriendId() { return friendId; }
    public void setFriendId(Long friendId) { this.friendId = friendId; }
    
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    
    public String getFriendEmail() { return friendEmail; }
    public void setFriendEmail(String friendEmail) { this.friendEmail = friendEmail; }
    
    public String getFriendDisplayName() { return friendDisplayName; }
    public void setFriendDisplayName(String friendDisplayName) { this.friendDisplayName = friendDisplayName; }
    
    public String getFriendAvatarUrl() { return friendAvatarUrl; }
    public void setFriendAvatarUrl(String friendAvatarUrl) { this.friendAvatarUrl = friendAvatarUrl; }
    
    public Short getFriendStatus() { return friendStatus; }
    public void setFriendStatus(Short friendStatus) { this.friendStatus = friendStatus; }
}
