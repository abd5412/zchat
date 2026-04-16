package com.abd.imserver.auth.dto;

import com.abd.imserver.auth.model.AuthCodeScene;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

public class SendCodeRequest {
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;
    
    @NotNull(message = "验证码场景不能为空")
    private AuthCodeScene scene;

    public SendCodeRequest() {
    }

    public SendCodeRequest(String email, AuthCodeScene scene) {
        this.email = email;
        this.scene = scene;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public AuthCodeScene getScene() {
        return scene;
    }

    public void setScene(AuthCodeScene scene) {
        this.scene = scene;
    }
}
