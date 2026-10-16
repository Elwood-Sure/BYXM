package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResetPasswordDTO {
    @NotBlank
    private String newPassword;

    @Size(min = 6, max = 20, message = "密码长度 6-20")
    public String getNewPassword() {
        return newPassword;
    }
}
