package com.strayanimal.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 登录日志实体
 */
@Data
@TableName("login_log")
public class LoginLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String username;

    private String role;

    /**
     * 登录类型：登录/登出
     */
    private String loginType;

    private String ipAddress;

    private String userAgent;

    /**
     * 状态：成功/失败
     */
    private String status;

    /**
     * 失败原因，成功时为null
     */
    private String failureReason;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
