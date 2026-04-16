package com.abd.imserver.friend.dto;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

public class HandleFriendRequest {
    
    @NotNull(message = "处理状态不能为空")
    @Pattern(regexp = "[12]", message = "状态只能是1(同意)或2(拒绝)")
    private String status;
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
}
