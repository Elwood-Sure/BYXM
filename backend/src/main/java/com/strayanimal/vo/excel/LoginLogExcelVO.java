package com.strayanimal.vo.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录日志 Excel 导出 VO
 */
@Data
public class LoginLogExcelVO {

    @ExcelProperty("ID")
    private Long id;

    @ExcelProperty("用户名")
    private String username;

    @ExcelProperty("角色")
    private String role;

    @ExcelProperty("登录类型")
    private String loginType;

    @ExcelProperty("IP地址")
    private String ipAddress;

    @ExcelProperty("状态")
    private String status;

    @ExcelProperty("失败原因")
    private String failureReason;

    @ExcelProperty("创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
