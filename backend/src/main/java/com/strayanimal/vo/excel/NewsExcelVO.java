package com.strayanimal.vo.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资讯导出 VO
 */
@Data
public class NewsExcelVO {

    @ExcelProperty("ID")
    private Long id;

    @ExcelProperty("标题")
    private String title;

    @ExcelProperty("分类")
    private String category;

    @ExcelProperty("作者")
    private String author;

    @ExcelProperty("状态")
    private String status;

    @ExcelProperty("来源")
    private String source;

    @ExcelProperty("摘要")
    private String summary;

    @ExcelProperty("创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @ExcelProperty("更新时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
