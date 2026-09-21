package com.strayanimal.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置
 * 配置静态资源映射，使上传的文件可通过 URL 直接访问
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final FileUploadConfig fileUploadConfig;

    /**
     * 配置静态资源映射
     * 将 /uploads/** 的请求映射到文件上传目录
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 获取访问 URL 前缀，去掉末尾的斜杠用于模式匹配
        String accessUrlPrefix = fileUploadConfig.getAccessUrlPrefix();
        String pattern = accessUrlPrefix + "**";

        // 获取上传目录的绝对路径
        String uploadPath = fileUploadConfig.getUploadPath();
        // 确保路径以 / 结尾，file: 协议需要
        if (!uploadPath.endsWith("/")) {
            uploadPath = uploadPath + "/";
        }
        String resourceLocation = "file:" + uploadPath;

        registry.addResourceHandler(pattern)
                .addResourceLocations(resourceLocation)
                .setCachePeriod(3600); // 缓存1小时
    }
}
