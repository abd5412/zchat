package com.abd.imserver.group.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class CreateGroupRequest {
    
    @NotBlank(message = "群组名称不能为空")
    @Size(max = 100, message = "群组名称不能超过100个字符")
    private String name;
    
    @Size(max = 500, message = "群组描述不能超过500个字符")
    private String description;
    
    private String avatarUrl;
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getDescription() {
        return description;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    public String getAvatarUrl() {
        return avatarUrl;
    }
    
    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
}
