package com.strayanimal.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量操作 DTO
 */
@Data
public class BatchOperationDTO {

    /**
     * 目标 ID 列表
     */
    @NotEmpty(message = "请选择要操作的记录")
    private List<Long> ids;

    /**
     * 目标状态（批量状态变更时使用）
     */
    private String status;

    /**
     * 操作备注/原因（批量拒绝等场景使用）
     */
    private String comment;
}
