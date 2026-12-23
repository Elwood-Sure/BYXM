package com.strayanimal.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 录入家访结果请求
 */
@Data
public class VisitResultDTO {

    @NotNull(message = "家访结果不能为空")
    private Boolean passed;

    /** 家访意见 */
    private String note;
}
