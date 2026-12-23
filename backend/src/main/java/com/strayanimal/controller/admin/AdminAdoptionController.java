package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.LogOperation;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.ArchiveUpdateDTO;
import com.strayanimal.dto.BatchOperationDTO;
import com.strayanimal.dto.ReviewDTO;
import com.strayanimal.dto.VisitResultDTO;
import com.strayanimal.dto.VisitScheduleDTO;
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
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String archiveResult) {
        Page<AdoptionApply> result = adoptionApplyService.queryReviewPage(page, size, status, archiveResult);
        return Result.ok(PageResult.of(result));
    }

    @Operation(summary = "编辑归档档案")
    @PutMapping("/{id}/archive")
    public Result<Void> updateArchive(@PathVariable Long id, @Valid @RequestBody ArchiveUpdateDTO body) {
        adoptionApplyService.updateArchive(id, body.getNote(), body.getArchiveResult());
        return Result.ok();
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

    @Operation(summary = "安排家访")
    @PostMapping("/{id}/visit")
    @LogOperation(action = "安排家访", targetType = "adoption")
    public Result<Void> scheduleVisit(@PathVariable Long id, @Valid @RequestBody VisitScheduleDTO body) {
        adoptionApplyService.scheduleVisit(id, body.getVisitTime(), body.getVisitNote(), body.getAssigneeId());
        return Result.ok();
    }

    @Operation(summary = "家访结果")
    @PostMapping("/{id}/visit-result")
    @LogOperation(action = "录入家访结果", targetType = "adoption")
    public Result<Void> visitResult(@PathVariable Long id, @Valid @RequestBody VisitResultDTO body) {
        adoptionApplyService.visitResult(id, Boolean.TRUE.equals(body.getPassed()), body.getNote());
        return Result.ok();
    }

    @Operation(summary = "确认接宠")
    @PostMapping("/{id}/pickup")
    @LogOperation(action = "确认接宠", targetType = "adoption")
    public Result<Void> pickup(@PathVariable Long id) {
        adoptionApplyService.markPickedUp(id);
        return Result.ok();
    }

    @Operation(summary = "完成领养/回访结案")
    @PostMapping("/{id}/complete")
    @LogOperation(action = "完成领养", targetType = "adoption")
    public Result<Void> complete(@PathVariable Long id,
                                 @Valid @RequestBody(required = false) ArchiveUpdateDTO body) {
        String note = body != null ? body.getNote() : null;
        String archiveResult = body != null ? body.getArchiveResult() : null;
        adoptionApplyService.completeAdoption(id, note, archiveResult);
        return Result.ok();
    }

}
