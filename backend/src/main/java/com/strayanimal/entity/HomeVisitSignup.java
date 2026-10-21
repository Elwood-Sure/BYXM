package com.strayanimal.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 家访任务报名（其他志愿者参加某次家访） */
@Data
@TableName("home_visit_signup")
public class HomeVisitSignup {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** adoption_apply.id */
    private Long applyId;

    private Long userId;

    /** 已报名/已取消 */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer isDeleted;
}
