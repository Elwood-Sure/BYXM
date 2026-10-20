package com.strayanimal.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 救助上报实体
 */
@Data
@TableName("rescue_report")
public class RescueReport {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String location;

    /** 救助点经度（高德坐标） */
    private BigDecimal lng;

    /** 救助点纬度（高德坐标） */
    private BigDecimal lat;

    private String description;

    private String images;

    private Integer animalCount;

    private String status;

    private Long handlerId;

    private String followNotes;

    @TableField(fill = FieldFill.INSERT)
    private String urgency;

    private String rescueType;

    private LocalDateTime createTime;

    private LocalDateTime resolveTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDeleted;
}