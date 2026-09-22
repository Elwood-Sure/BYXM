package com.strayanimal.service.impl;

import com.strayanimal.config.FileUploadConfig;
import com.strayanimal.exception.FileException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CQ-5：上传校验 —— 文件扩展名白名单 + 文件头魔数 + 图片解码校验单元测试
 * <p>覆盖 SEC-3（P1 已实现）的核心防护：空文件 / 超大小 / 非法扩展名 /
 * 伪造扩展名（文本冒充图片）/ 合法图片上传。</p>
 */
class FileServiceImplTest {

    @TempDir
    Path tempDir;

    private FileUploadConfig fileUploadConfig;
    private FileServiceImpl fileService;

    /** 1x1 透明 PNG（含完整 IHDR/IDAT/IEND，ImageIO 可解码） */
    private static final byte[] VALID_PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    @BeforeEach
    void setUp() {
        fileUploadConfig = new FileUploadConfig();
        fileUploadConfig.setUploadPath(tempDir.toString());
        fileService = new FileServiceImpl(fileUploadConfig);
    }

    @Test
    @DisplayName("空文件上传被拒绝")
    void upload_emptyFile_shouldReject() {
        MockMultipartFile file = new MockMultipartFile("file", "a.jpg", "image/jpeg", new byte[0]);
        assertThrows(FileException.class, () -> fileService.upload(file));
    }

    @Test
    @DisplayName("超过大小上限的文件被拒绝")
    void upload_oversizeFile_shouldReject() {
        byte[] big = new byte[5 * 1024 * 1024 + 1];
        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg", big);
        assertThrows(FileException.class, () -> fileService.upload(file));
    }

    @Test
    @DisplayName("非法扩展名被拒绝")
    void upload_illegalExtension_shouldReject() {
        MockMultipartFile file = new MockMultipartFile("file", "evil.txt", "text/plain",
                "hello".getBytes(StandardCharsets.UTF_8));
        assertThrows(FileException.class, () -> fileService.upload(file));
    }

    @Test
    @DisplayName("伪造扩展名（文本内容改名 .jpg）被魔数校验拦截")
    void upload_fakeJpgContent_shouldReject() {
        MockMultipartFile file = new MockMultipartFile("file", "fake.jpg", "image/jpeg",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));
        assertThrows(FileException.class, () -> fileService.upload(file));
    }

    @Test
    @DisplayName("合法 PNG 上传成功并返回 /uploads/ 前缀访问路径")
    void upload_validPng_shouldSucceed() {
        MockMultipartFile file = new MockMultipartFile("file", "ok.png", "image/png", VALID_PNG);
        String url = assertDoesNotThrow(() -> fileService.upload(file));
        assertNotNull(url);
        assertTrue(url.startsWith("/uploads/"), "访问路径应以 /uploads/ 开头，实际: " + url);
        assertTrue(url.endsWith(".png"), "访问路径应以 .png 结尾，实际: " + url);
    }

    @Test
    @DisplayName("合法 WEBP（仅魔数校验，JDK 无解码器）上传成功")
    void upload_validWebpMagic_shouldSucceed() {
        byte[] webp = new byte[20];
        byte[] magic = "RIFF".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(magic, 0, webp, 0, 4);
        byte[] webpTag = "WEBP".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(webpTag, 0, webp, 8, 4);
        MockMultipartFile file = new MockMultipartFile("file", "ok.webp", "image/webp", webp);
        String url = assertDoesNotThrow(() -> fileService.upload(file));
        assertTrue(url.startsWith("/uploads/"));
    }
}
