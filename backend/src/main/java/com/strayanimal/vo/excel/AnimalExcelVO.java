package com.strayanimal.vo.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 动物 Excel 导出 VO
 */
@Data
public class AnimalExcelVO {

    @ExcelProperty("ID")
    private Long id;

    @ExcelProperty("名称")
    private String name;

    @ExcelProperty("物种")
    private String species;

    @ExcelProperty("品种")
    private String breed;

    @ExcelProperty("性别")
    private String gender;

    @ExcelProperty("年龄")
    private String age;

    @ExcelProperty("状态")
    private String status;

    @ExcelProperty("体型")
    private String size;

    @ExcelProperty("毛色")
    private String color;

    @ExcelProperty("是否疫苗")
    private String vaccinated;

    @ExcelProperty("是否绝育")
    private String neutered;

    @ExcelProperty("救助站位置")
    private String shelterLocation;

    @ExcelProperty("描述")
    private String description;

    @ExcelProperty("创建时间")
    @DateTimeFormat("yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
}
