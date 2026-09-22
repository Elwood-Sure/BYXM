package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.entity.OperationLog;
import com.strayanimal.service.ExportService;
import com.strayanimal.service.OperationLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "操作日志（管理端）")
@RestController
@RequestMapping("/api/admin/logs")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminLogController {

    private final OperationLogService operationLogService;
    private final ExportService exportService;

    @Operation(summary = "操作日志列表")
    @GetMapping
    public Result<PageResult<OperationLog>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String action) {
        Page<OperationLog> result = operationLogService.queryPage(page, size, username, action);
        return Result.ok(PageResult.of(result));
    }

    @Operation(summary = "导出操作日志Excel")
    @GetMapping("/export")
    public void exportOperationLogs(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) java.time.LocalDateTime startTime,
            @RequestParam(required = false) java.time.LocalDateTime endTime,
            HttpServletResponse response) {
        exportService.exportOperationLogs(response, username, action, startTime, endTime);
    }
}