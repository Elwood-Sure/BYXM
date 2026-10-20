package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class VolunteerApplyDTO {
    @NotBlank(message = "姓名不能为空")
    @Size(max = 50)
    private String name;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    private String email;

    @NotBlank(message = "服务类型不能为空")
    private String type;

    private String availableTime;

    @Size(max = 500)
    private String message;
}
