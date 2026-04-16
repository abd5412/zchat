package com.abd.imserver.friend.dto;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

public class SendFriendRequest {
    
    @NotNull(message = "目标用户ID不能为空")
    private Long toUserId;
    
    @Size(max = 200, message = "申请消息不能超过200个字符")
    private String message;
    
    public Long getToUserId() {
        return toUserId;
    }
    
    public void setToUserId(Long toUserId) {
        this.toUserId = toUserId;
    }
    
    public String getMessage() {
        return message;
    }
    
    public void setMessage(String message) {
        this.message = message;
    }
}
