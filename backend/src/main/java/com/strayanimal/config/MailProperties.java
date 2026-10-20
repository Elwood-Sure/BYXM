package com.strayanimal.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 邮箱 SMTP 配置（QQ 邮箱等，授权码通过环境变量注入）。
 */
@Data
@Component
@ConfigurationProperties(prefix = "mail.smtp")
public class MailProperties {

    /** SMTP 主机，默认 smtp.qq.com */
    private String host = "smtp.qq.com";

    /** SMTP 端口，默认 465（SSL） */
    private int port = 465;

    /** 发信邮箱账号 */
    private String username;

    /** SMTP 授权码（非登录密码） */
    private String password;

    /** 发信人显示名 */
    private String fromName = "流浪动物救助领养平台";
}
