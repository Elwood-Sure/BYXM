package com.strayanimal.controller.user;

import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.Result;
import com.strayanimal.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "用户文件上传")
@RestController
@RequestMapping("/api/user/upload")
@RequiredArgsConstructor
@RequireRole({"USER", "ADMIN", "SUPER_ADMIN"})
public class UserFileController {

    private final FileService fileService;

    @Operation(summary = "上传图片（登录用户，救助上报等场景使用）")
    @PostMapping
    public Result<String> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(fileService.upload(file));
    }
}
