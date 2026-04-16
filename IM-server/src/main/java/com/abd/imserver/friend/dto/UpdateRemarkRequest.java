package com.abd.imserver.friend.dto;

import javax.validation.constraints.Size;

public class UpdateRemarkRequest {
    
    @Size(max = 60, message = "备注不能超过60个字符")
    private String remark;
    
    public String getRemark() {
        return remark;
    }
    
    public void setRemark(String remark) {
        this.remark = remark;
    }
}
