package com.strayanimal.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 动物健康/检疫档案 */
@Data
@TableName("animal_health_record")
public class AnimalHealthRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long animalId;

    /** 疫苗/驱虫/体检/治疗/检疫/其他 */
    private String recordType;

    /** 结果：正常/异常/合格/不合格/已完成 */
    private String result;

    /** 发生时间 */
    private LocalDateTime recordTime;

    /** 下次提醒时间 */
    private LocalDateTime nextTime;

    /** 备注/医嘱 */
    private String note;

    /** 操作人 */
    private String operator;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDeleted;
}
