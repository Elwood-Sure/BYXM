package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 领养申请请求
 */
@Data
public class AdoptionApplyDTO {

    @NotNull(message = "动物ID不能为空")
    private Long animalId;

    @NotBlank(message = "申请人姓名不能为空")
    private String applicantName;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    private String email;

    @NotBlank(message = "地址不能为空")
    private String address;

    /** 住房类型：自有 / 租赁 / 宿舍 */
    @NotBlank(message = "住房类型不能为空")
    private String housingType;

    /** 是否有养宠经验：是 / 否 */
    @NotBlank(message = "养宠经验不能为空")
    private String hasExperience;

    @NotBlank(message = "领养原因不能为空")
    private String reason;

    private String income;
}