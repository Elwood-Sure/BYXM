package com.strayanimal.vo.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 领养申请 Excel 导出 VO
 */
@Data
public class AdoptionExcelVO {

    @ExcelProperty("ID")
    private Long id;

    @ExcelProperty("申请人姓名")
    private String applicantName;

    @ExcelProperty("手机号")
    private String phone;

    @ExcelProperty("邮箱")
    private String email;

    @ExcelProperty("动物ID")
    private Long animalId;

    @ExcelProperty("动物名称")
    private String animalName;

    @ExcelProperty("状态")
    private String status;

    @ExcelProperty("住房类型")
    private String housingType;

    @ExcelProperty("是否有养宠经验")
    private String hasExperience;

    @ExcelProperty("领养原因")
    private String reason;

    @ExcelProperty("审核意见")
    private String reviewComment;

    @ExcelProperty("创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @ExcelProperty("审核时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime reviewTime;
}
