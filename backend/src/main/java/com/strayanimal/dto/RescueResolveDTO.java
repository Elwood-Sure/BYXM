package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 救助解决/结案请求
 */
@Data
public class RescueResolveDTO {

    @NotBlank(message = "处理结果状态不能为空")
    private String status;

    /** 处理备注/后续跟进说明 */
    private String followNotes;
}