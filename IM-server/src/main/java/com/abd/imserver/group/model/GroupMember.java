package com.abd.imserver.group.model;

import java.time.OffsetDateTime;

public class GroupMember {
    private Long id;
    private Long groupId;
    private Long userId;
    private Short role; // 0:成员 1:管理员 2:群主
    private String groupNickname;
    private OffsetDateTime joinTime;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    
    // 用户信息
    private String userEmail;
    private String userDisplayName;
    private String userAvatarUrl;
    
    public GroupMember() {}
    
    public GroupMember(Long id, Long groupId, Long userId, Short role, String groupNickname,
                       OffsetDateTime joinTime, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.groupId = groupId;
        this.userId = userId;
        this.role = role;
        this.groupNickname = groupNickname;
        this.joinTime = joinTime;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }
    
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Long getGroupId() { return groupId; }
    public void setGroupId(Long groupId) { this.groupId = groupId; }
    
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    
    public Short getRole() { return role; }
    public void setRole(Short role) { this.role = role; }
    
    public String getGroupNickname() { return groupNickname; }
    public void setGroupNickname(String groupNickname) { this.groupNickname = groupNickname; }
    
    public OffsetDateTime getJoinTime() { return joinTime; }
    public void setJoinTime(OffsetDateTime joinTime) { this.joinTime = joinTime; }
    
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }
    
    public String getUserDisplayName() { return userDisplayName; }
    public void setUserDisplayName(String userDisplayName) { this.userDisplayName = userDisplayName; }
    
    public String getUserAvatarUrl() { return userAvatarUrl; }
    public void setUserAvatarUrl(String userAvatarUrl) { this.userAvatarUrl = userAvatarUrl; }
}
