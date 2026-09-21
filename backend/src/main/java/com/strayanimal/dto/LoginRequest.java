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
     * 图形验证码 Key（可选，不传则跳过图形验证码校验）
     */
    private String captchaKey;

    /**
     * 图形验证码值（可选，需与 captchaKey 配合使用）
     */
    private String captchaCode;
}