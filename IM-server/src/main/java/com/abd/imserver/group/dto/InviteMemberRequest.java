package com.abd.imserver.group.dto;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

public class InviteMemberRequest {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @Size(max = 60, message = "群内昵称不能超过60个字符")
    private String groupNickname;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getGroupNickname() {
        return groupNickname;
    }

    public void setGroupNickname(String groupNickname) {
        this.groupNickname = groupNickname;
    }
}
