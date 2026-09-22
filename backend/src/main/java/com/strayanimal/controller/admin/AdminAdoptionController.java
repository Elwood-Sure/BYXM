package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.LogOperation;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.BatchOperationDTO;
import com.strayanimal.dto.ReviewDTO;
import com.strayanimal.entity.AdoptionApply;
import com.strayanimal.service.AdoptionApplyService;
import com.strayanimal.service.ExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "领养审核（管理端）")
@RestController
@RequestMapping("/api/admin/adoptions")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminAdoptionController {

    private final AdoptionApplyService adoptionApplyService;
    private final ExportService exportService;

    @Operation(summary = "领养审核列表")
    @GetMapping
    public Result<PageResult<AdoptionApply>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        // keyword 预留扩展，当前通过 status 筛选
        Page<AdoptionApply> result = adoptionApplyService.queryReviewPage(page, size, status);
        return Result.ok(PageResult.of(result));
    }

    @Operation(summary = "导出领养Excel")
    @GetMapping("/export")
    public void exportAdoptions(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) java.time.LocalDateTime startTime,
            @RequestParam(required = false) java.time.LocalDateTime endTime,
            HttpServletResponse response) {
        exportService.exportAdoptions(response, status, startTime, endTime);
    }

    @Operation(summary = "领养申请详情")
    @GetMapping("/{id}")
    public Result<AdoptionApply> detail(@PathVariable Long id) {
        return Result.ok(adoptionApplyService.getById(id));
    }

    @Operation(summary = "审核领养申请")
    @PostMapping("/{id}/review")
    @LogOperation(action = "审核领养", targetType = "adoption_apply")
    public Result<Void> review(@PathVariable Long id, @Valid @RequestBody ReviewDTO dto) {
        adoptionApplyService.review(id, dto.getStatus(), dto.getComment());
        return Result.ok("领养审核成功",null);
    }

    @Operation(summary = "签署领养协议")
    @PostMapping("/{id}/sign")
    @LogOperation(action = "签署协议", targetType = "adoption_apply")
    public Result<Void> sign(@PathVariable Long id) {
        adoptionApplyService.signAgreement(id);
        return Result.ok("协议已签署", null);
    }

    @Operation(summary = "批量审核领养申请")
    @PostMapping("/batch/review")
    @LogOperation(action = "批量审核领养", targetType = "adoption_apply")
    public Result<Void> batchReview(@Valid @RequestBody BatchOperationDTO dto) {
        adoptionApplyService.batchReview(dto.getIds(), dto.getStatus(), dto.getComment());
        return Result.ok();
    }
}
