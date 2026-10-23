package com.strayanimal.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 领养回访记录（支持多次） */
@Data
@TableName("adoption_follow_up")
public class AdoptionFollowUp {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long applyId;

    private Long userId;

    private String note;

    private String images;

    /** 电话回访/上门回访/线上回访 */
    private String followType;

    /** 良好/一般/异常 */
    private String result;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableLogic
    private Integer isDeleted;
}
