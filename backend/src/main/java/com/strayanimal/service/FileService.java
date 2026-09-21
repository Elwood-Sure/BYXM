package com.strayanimal.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileService {

    /**
     * 上传文件并返回访问URL
     * @param file 上传的文件
     * @return 文件访问URL
     */
    String upload(MultipartFile file);
}