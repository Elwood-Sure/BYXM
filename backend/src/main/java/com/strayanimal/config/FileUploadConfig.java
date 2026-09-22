package com.strayanimal.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 文件上传配置
 */
@Slf4j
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

    /**
     * 将相对上传路径解析为绝对路径（基于进程工作目录），并确保目录存在。
     * 相对路径在不同启动方式（IDE / jar / 容器）下会产生歧义，统一收敛为绝对路径。
     */
    @PostConstruct
    public void init() {
        Path path = Paths.get(uploadPath);
        if (!path.isAbsolute()) {
            path = Paths.get(System.getProperty("user.dir")).resolve(uploadPath).normalize();
        }
        try {
            Files.createDirectories(path);
        } catch (IOException e) {
            log.warn("创建上传目录失败，将延迟到首次上传时处理: {}", path, e);
        }
        this.uploadPath = path.toString();
        log.info("文件上传根目录（绝对路径）: {}", uploadPath);
    }
}