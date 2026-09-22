package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登录请求
 */
@Data
public class LoginRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    /**
     * 图形验证码 Key（必填，登录强制校验图形验证码，防止撞库）
     */
    @NotBlank(message = "图形验证码不能为空")
    private String captchaKey;

    /**
     * 图形验证码值（必填，需与 captchaKey 配合使用）
     */
    @NotBlank(message = "图形验证码不能为空")
    private String captchaCode;
}