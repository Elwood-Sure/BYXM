package com.strayanimal.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 动物信息实体
 */
@Data
@TableName("animal")
public class Animal {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String species;

    private String breed;

    private String age;

    private String gender;

    private String size;

    private String healthStatus;

    private String vaccinated;

    private String sterilized;

    private String description;

    private String imageUrls;

    private String status;

    private String shelterLocation;

    /** 救助站经度（高德坐标） */
    private BigDecimal lng;

    /** 救助站纬度（高德坐标） */
    private BigDecimal lat;

    @TableField(fill = FieldFill.INSERT)
    private String deworming;

    private String treatmentRecord;

    private String rescueStory;

    /** 检疫状态：待检疫/检疫中/合格/不合格/免检疫 */
    private String quarantineStatus;

    /** 检疫时间 */
    private LocalDateTime quarantineTime;

    /** 检疫证号/说明 */
    private String quarantineCertNo;

    /** 检疫备注 */
    private String quarantineNote;

    private String urgency;

    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDeleted;
}