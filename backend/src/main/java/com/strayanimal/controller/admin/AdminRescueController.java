package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.LogOperation;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.BatchOperationDTO;
import com.strayanimal.dto.RescueResolveDTO;
import com.strayanimal.entity.RescueReport;
import com.strayanimal.service.ExportService;
import com.strayanimal.service.RescueReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "救助管理（管理端）")
@RestController
@RequestMapping("/api/admin/rescues")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminRescueController {

    private final RescueReportService rescueReportService;
    private final ExportService exportService;

    @Operation(summary = "救助列表")
    @GetMapping
    public Result<PageResult<RescueReport>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        Page<RescueReport> result = rescueReportService.queryPage(page, size, status);
        return Result.ok(PageResult.of(result));
    }

    @Operation(summary = "导出救助Excel")
    @GetMapping("/export")
    public void exportRescues(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) java.time.LocalDateTime startTime,
            @RequestParam(required = false) java.time.LocalDateTime endTime,
            HttpServletResponse response) {
        exportService.exportRescues(response, status, startTime, endTime);
    }

    @Operation(summary = "救助详情")
    @GetMapping("/{id}")
    public Result<RescueReport> detail(@PathVariable Long id) {
        return Result.ok(rescueReportService.getById(id));
    }

    @Operation(summary = "接单处理救助")
    @PutMapping("/{id}/handle")
    @LogOperation(action = "处理救助", targetType = "rescue_report")
    public Result<Void> handle(@PathVariable Long id) {
        rescueReportService.handle(id);
        return Result.ok("救助接单处理成功", null);
    }

    @Operation(summary = "解决/结案救助")
    @PutMapping("/{id}/resolve")
    @LogOperation(action = "处理救助", targetType = "rescue_report")
    public Result<Void> resolve(@PathVariable Long id, @Valid @RequestBody RescueResolveDTO dto) {
        rescueReportService.resolve(id, dto.getStatus(), dto.getFollowNotes());
        return Result.ok("救助结案成功", null);
    }

    @Operation(summary = "批量结案救助")
    @PostMapping("/batch/resolve")
    @LogOperation(action = "批量结案救助", targetType = "rescue_report")
    public Result<Void> batchResolve(@Valid @RequestBody BatchOperationDTO dto) {
        rescueReportService.batchResolve(dto.getIds(), dto.getStatus(), dto.getComment());
        return Result.ok();
    }
}