package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 审核请求（领养审核）
 */
@Data
public class ReviewDTO {

    @NotBlank(message = "审核结果不能为空")
    private String status;

    /** 拒绝原因（拒绝时必填，由Service层校验） */
    private String comment;
}