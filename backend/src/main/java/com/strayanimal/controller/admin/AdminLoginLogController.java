package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.entity.LoginLog;
import com.strayanimal.service.ExportService;
import com.strayanimal.service.LoginLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@Tag(name = "登录日志（管理端）")
@RestController
@RequestMapping("/api/admin/login-logs")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminLoginLogController {

    private final LoginLogService loginLogService;
    private final ExportService exportService;

    @Operation(summary = "登录日志列表")
    @GetMapping
    public Result<PageResult<LoginLog>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String loginType,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        Page<LoginLog> result = loginLogService.queryPage(page, size, username, status, loginType, startTime, endTime);
        return Result.ok(PageResult.of(result));
    }

    @Operation(summary = "导出登录日志Excel")
    @GetMapping("/export")
    public void exportLoginLogs(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) java.time.LocalDateTime startTime,
            @RequestParam(required = false) java.time.LocalDateTime endTime,
            HttpServletResponse response) {
        exportService.exportLoginLogs(response, username, status, startTime, endTime);
    }
}
