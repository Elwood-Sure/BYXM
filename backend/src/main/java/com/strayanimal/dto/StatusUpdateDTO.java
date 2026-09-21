package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 状态变更请求（动物状态/用户状态等）
 */
@Data
public class StatusUpdateDTO {

    @NotBlank(message = "状态不能为空")
    private String status;
}