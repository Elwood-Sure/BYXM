package com.strayanimal.service.impl;

import com.strayanimal.config.FileUploadConfig;
import com.strayanimal.exception.FileException;
import com.strayanimal.service.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private final FileUploadConfig fileUploadConfig;

    @Override
    public String upload(MultipartFile file) {
        // 检查文件是否为空
        if (file == null || file.isEmpty()) {
            throw new FileException("上传文件不能为空");
        }

        // 检查文件大小
        long maxFileSize = fileUploadConfig.getMaxFileSize();
        if (file.getSize() > maxFileSize) {
            long sizeMb = maxFileSize / (1024 * 1024);
            throw new FileException("文件大小不能超过" + sizeMb + "MB");
        }

        // 检查文件扩展名
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.contains(".")) {
            throw new FileException("不支持的文件格式");
        }
        String extension = originalFilename.substring(originalFilename.lastIndexOf(".") + 1).toLowerCase();
        Set<String> allowedExtensions = Arrays.stream(fileUploadConfig.getAllowedExtensions())
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
        if (!allowedExtensions.contains(extension)) {
            String extList = String.join("、", fileUploadConfig.getAllowedExtensions());
            throw new FileException("仅支持 " + extList + " 格式的图片");
        }

        // 按日期分目录存储
        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String newFilename = UUID.randomUUID().toString().replace("-", "") + "." + extension;

        String uploadPath = fileUploadConfig.getUploadPath();
        Path targetDir = Paths.get(uploadPath, dateDir);
        try {
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(newFilename);
            file.transferTo(targetFile.toFile());
            log.info("文件上传成功: {}", targetFile.toAbsolutePath());

            String accessUrlPrefix = fileUploadConfig.getAccessUrlPrefix();
            String relativePath = dateDir + "/" + newFilename;
            return accessUrlPrefix + relativePath;
        } catch (IOException e) {
            log.error("文件上传失败", e);
            throw new FileException("文件上传失败，请稍后重试");
        }
    }
}
