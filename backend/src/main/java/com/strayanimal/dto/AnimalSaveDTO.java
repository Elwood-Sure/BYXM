package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 动物信息新增/编辑请求
 */
@Data
public class AnimalSaveDTO {

    @NotBlank(message = "动物名称不能为空")
    private String name;

    @NotBlank(message = "物种不能为空")
    private String species;

    private String breed;

    /** 年龄描述（如“2岁”），与 animal.age VARCHAR 字段一致，避免 BeanUtils 复制丢失 */
    private String age;

    @NotBlank(message = "性别不能为空")
    private String gender;

    private String size;

    private String healthStatus;

    private String vaccinated;

    private String sterilized;

    private String description;

    /** 图片 URL，逗号分隔 */
    private String imageUrls;

    private String shelterLocation;

    /** 救助站经度（高德坐标，可选） */
    private BigDecimal lng;

    /** 救助站纬度（高德坐标，可选） */
    private BigDecimal lat;

    private String status;
}