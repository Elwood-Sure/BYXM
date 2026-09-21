package com.strayanimal.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 文件上传配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "file.upload")
public class FileUploadConfig {

    /** 文件上传根目录 */
    private String uploadPath = "upload";

    /** 允许的图片格式 */
    private String[] allowedExtensions = {"jpg", "jpeg", "png", "webp"};

    /** 单文件最大大小（字节） */
    private long maxFileSize = 5 * 1024 * 1024;

    /** 单次请求最大大小（字节） */
    private long maxRequestSize = 20 * 1024 * 1024;

    /** 文件访问 URL 前缀 */
    private String accessUrlPrefix = "/uploads/";
}