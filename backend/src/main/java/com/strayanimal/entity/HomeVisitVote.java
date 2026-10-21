package com.strayanimal.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/** 家访结果投票（参与人一人一票） */
@Data
@TableName("home_visit_vote")
public class HomeVisitVote {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long applyId;

    private Long userId;

    /** 1=通过 0=不通过 */
    private Integer passed;

    private String note;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableLogic
    private Integer isDeleted;
}
