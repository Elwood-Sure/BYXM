package com.strayanimal.dto;

import lombok.Data;

/**
 * 领养归档/结案信息
 */
@Data
public class ArchiveUpdateDTO {

    /** 归档说明 / 审核备注 */
    private String note;

    /** 归档结果：良好 / 一般 / 异常 */
    private String archiveResult;
}
