package com.strayanimal.dto;

import lombok.Data;

/**
 * 安排家访请求
 */
@Data
public class VisitScheduleDTO {

    /** 家访时间（yyyy-MM-dd HH:mm 或 ISO 格式） */
    private String visitTime;

    /** 家访备注 */
    private String visitNote;

    /** 指派工作人员 ID（可选） */
    private Long assigneeId;
}
