package com.strayanimal.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 阿里云「号码认证-短信认证」配置（环境变量注入，敏感项严禁硬编码）。
 * <p>
 * 对应 application.yml / application-prod.yml 的 sms.aliyun 配置段，
 * 所有值均通过环境变量注入（.env / Docker Compose / 系统环境变量）。
 * </p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "sms.aliyun")
public class SmsProperties {

    /** 阿里云 AccessKeyId */
    private String accessKeyId;

    /** 阿里云 AccessKeySecret */
    private String accessKeySecret;

    /** 短信签名（号码认证-短信认证服务赠送签名：恒创联众） */
    private String signName;

    /** 短信模板 Code（号码认证-短信认证服务模板：100001） */
    private String templateCode;

    /** 服务端点，默认 dypnsapi.aliyuncs.com */
    private String endpoint = "dypnsapi.aliyuncs.com";

    /** 认证方案名称，选填；不填由阿里云按规则选择默认方案 */
    private String schemeName;

    /** 动态验证码长度，默认 6 位 */
    private Long codeLength = 6L;

    /** 动态验证码有效期（秒），默认 300 秒（5 分钟） */
    private Long validTime = 300L;
}
