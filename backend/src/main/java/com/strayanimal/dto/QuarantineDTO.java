package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 登记检疫结果请求
 */
@Data
public class QuarantineDTO {

    @NotNull(message = "动物ID不能为空")
    private Long animalId;

    @NotBlank(message = "检疫状态不能为空")
    private String quarantineStatus;

    /** 检疫证号/说明 */
    private String quarantineCertNo;

    /** 检疫备注 */
    private String quarantineNote;

    /** 操作人（可选，默认管理员） */
    private String operator;
}
