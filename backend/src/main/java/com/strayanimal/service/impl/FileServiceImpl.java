package com.strayanimal.service.impl;

import com.strayanimal.config.FileUploadConfig;
import com.strayanimal.exception.FileException;
import com.strayanimal.service.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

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

        // 安全加固（SEC-3）：文件头（魔数）校验 + 图片解码校验，
        // 防止伪造扩展名上传 HTML/脚本等非图片内容
        validateImageContent(file, extension);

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

    /**
     * 校验上传文件内容与扩展名是否一致：
     * 1) 读取文件头魔数，与扩展名对应的真实格式比对；
     * 2) 对 ImageIO 可解码的格式（jpg/png/gif/bmp）执行图片解码校验。
     * webp 无 JDK 内置解码器，仅做 RIFF/WEBP 魔数校验。
     */
    private void validateImageContent(MultipartFile file, String extension) {
        try (InputStream in = file.getInputStream()) {
            byte[] header = new byte[16];
            int read = in.read(header);
            if (read < 4) {
                throw new FileException("文件内容不完整或不是有效图片");
            }

            boolean magicOk;
            switch (extension) {
                case "jpg":
                case "jpeg":
                    magicOk = read >= 3 && (header[0] & 0xFF) == 0xFF
                            && (header[1] & 0xFF) == 0xD8
                            && (header[2] & 0xFF) == 0xFF;
                    break;
                case "png":
                    magicOk = read >= 8
                            && (header[0] & 0xFF) == 0x89
                            && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                            && (header[4] & 0xFF) == 0x0D
                            && (header[5] & 0xFF) == 0x0A
                            && (header[6] & 0xFF) == 0x1A
                            && (header[7] & 0xFF) == 0x0A;
                    break;
                case "gif":
                    magicOk = read >= 4
                            && header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8';
                    break;
                case "webp":
                    // RIFF .... WEBP
                    magicOk = read >= 12
                            && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                            && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
                    break;
                default:
                    throw new FileException("不支持的文件格式: ." + extension);
            }
            if (!magicOk) {
                throw new FileException("文件内容与扩展名不匹配，仅支持真实图片文件");
            }

            // 对 JDK ImageIO 可解码的格式执行图片解码校验
            if ("jpg".equals(extension) || "jpeg".equals(extension) || "png".equals(extension) || "gif".equals(extension)) {
                try (InputStream imgIn = file.getInputStream()) {
                    BufferedImage image = ImageIO.read(imgIn);
                    if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                        throw new FileException("文件内容不是有效图片，无法解码");
                    }
                }
            }
        } catch (FileException e) {
            throw e;
        } catch (IOException e) {
            log.error("上传文件读取失败", e);
            throw new FileException("文件读取失败，请重试");
        }
    }
}
