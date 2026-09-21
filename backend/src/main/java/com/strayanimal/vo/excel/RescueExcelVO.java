package com.strayanimal.vo.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 救助上报 Excel 导出 VO
 */
@Data
public class RescueExcelVO {

    @ExcelProperty("ID")
    private Long id;

    @ExcelProperty("上报人")
    private String userName;

    @ExcelProperty("地点")
    private String location;

    @ExcelProperty("描述")
    private String description;

    @ExcelProperty("动物数量")
    private Integer animalCount;

    @ExcelProperty("状态")
    private String status;

    @ExcelProperty("处理人")
    private String handlerName;

    @ExcelProperty("跟进说明")
    private String followNotes;

    @ExcelProperty("创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @ExcelProperty("解决时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime resolveTime;
}
