package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 提交领养回访请求
 */
@Data
public class FollowUpDTO {

    @NotBlank(message = "请填写回访内容")
    private String note;

    /** 回访图片 URL，逗号分隔 */
    private String images;

    /** 回访方式：线上回访 / 实地回访 */
    private String followType;

    /** 回访结论：良好 / 一般 / 异常 */
    private String result;
}
