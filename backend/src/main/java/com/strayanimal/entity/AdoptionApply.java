package com.strayanimal.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 领养申请实体
 */
@Data
@TableName("adoption_apply")
public class AdoptionApply {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long animalId;

    private Long userId;

    private String applicantName;

    private String phone;

    private String email;

    private String address;

    private String housingType;

    private String hasExperience;

    private String reason;

    private String status;

    private String reviewComment;

    private Long reviewerId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    private LocalDateTime reviewTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    private String income;

    private String visitStatus;

    private LocalDateTime visitTime;

    private String visitNote;
    /** 家访主责工作人员 userId（志愿者申请已通过） */
    private Long visitAssigneeId;

    private Integer agreementSigned;

    private LocalDateTime signTime;

    private LocalDateTime pickTime;

    private String followUpNote;
    /** 归档结论：良好/一般/异常 */
    private String archiveResult;

    private String followUpImages;

    private LocalDateTime followUpTime;

    /** 逻辑删除：0-未删除 1-已删除 */
    @TableLogic
    private Integer isDeleted;
}