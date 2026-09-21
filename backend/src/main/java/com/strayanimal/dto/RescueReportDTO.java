package com.strayanimal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 救助上报请求
 */
@Data
public class RescueReportDTO {

    @NotBlank(message = "救助位置不能为空")
    private String location;

    @NotBlank(message = "救助描述不能为空")
    private String description;

    /** 逗号分隔的图片URL */
    private String images;

    @NotNull(message = "动物数量不能为空")
    private Integer animalCount;

    /** 救助点经度（高德坐标，可选） */
    private BigDecimal lng;

    /** 救助点纬度（高德坐标，可选） */
    private BigDecimal lat;
}