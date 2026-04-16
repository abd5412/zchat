package com.abd.imserver.admin.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public class UpdateAdminRoleRequest {

    @NotNull(message = "是否为管理员不能为空")
    private Boolean isAdmin;

    @Min(value = 1, message = "管理员角色只能是1或2")
    @Max(value = 2, message = "管理员角色只能是1或2")
    private Short role;

    public Boolean getIsAdmin() {
        return isAdmin;
    }

    public void setIsAdmin(Boolean isAdmin) {
        this.isAdmin = isAdmin;
    }

    public Short getRole() {
        return role;
    }

    public void setRole(Short role) {
        this.role = role;
    }
}
