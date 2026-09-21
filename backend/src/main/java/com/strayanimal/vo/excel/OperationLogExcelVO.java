package com.strayanimal.vo.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志 Excel 导出 VO
 */
@Data
public class OperationLogExcelVO {

    @ExcelProperty("ID")
    private Long id;

    @ExcelProperty("用户名")
    private String username;

    @ExcelProperty("操作")
    private String action;

    @ExcelProperty("目标类型")
    private String targetType;

    @ExcelProperty("目标ID")
    private Long targetId;

    @ExcelProperty("详情")
    private String detail;

    @ExcelProperty("IP地址")
    private String ipAddress;

    @ExcelProperty("创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
