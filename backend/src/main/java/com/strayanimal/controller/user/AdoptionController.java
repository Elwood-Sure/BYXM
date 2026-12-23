package com.strayanimal.controller.user;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.AdoptionApplyDTO;
import com.strayanimal.dto.ArchiveUpdateDTO;
import com.strayanimal.dto.FollowUpDTO;
import com.strayanimal.entity.AdoptionApply;
import com.strayanimal.service.AdoptionApplyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "领养接口（用户端）")
@RestController
@RequestMapping("/api/adoption")
@RequiredArgsConstructor
@RequireRole({"USER", "ADMIN", "SUPER_ADMIN"})
public class AdoptionController {

    private final AdoptionApplyService adoptionApplyService;

    @Operation(summary = "提交领养申请")
    @PostMapping("/apply")
    public Result<Void> apply(@Valid @RequestBody AdoptionApplyDTO dto) {
        adoptionApplyService.apply(dto);
        return Result.ok();
    }

    @Operation(summary = "我的申请列表")
    @GetMapping("/my")
    public Result<PageResult<AdoptionApply>> my(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<AdoptionApply> result = adoptionApplyService.queryMyPage(page, size);
        return Result.ok(PageResult.of(result));
    }

    @Operation(summary = "领养申请详情")
    @GetMapping("/{id}")
    public Result<AdoptionApply> detail(@PathVariable Long id) {
        return Result.ok(adoptionApplyService.getMyDetail(id));
    }

    @Operation(summary = "撤回领养申请")
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        adoptionApplyService.cancelApply(id);
        return Result.ok("申请已撤回", null);
    }

    @Operation(summary = "用户签署领养协议")
    @PostMapping("/{id}/sign")
    public Result<Void> sign(@PathVariable Long id) {
        adoptionApplyService.userSignAgreement(id);
        return Result.ok();
    }

    @Operation(summary = "提交领养回访（可多次）")
    @PostMapping("/{id}/follow-up")
    public Result<Void> followUp(@PathVariable Long id, @Valid @RequestBody FollowUpDTO body) {
        adoptionApplyService.submitFollowUp(id, body.getNote(), body.getImages(), body.getFollowType(), body.getResult());
        return Result.ok();
    }

    @Operation(summary = "回访记录列表")
    @GetMapping("/{id}/follow-ups")
    public Result<java.util.List<com.strayanimal.entity.AdoptionFollowUp>> followUps(@PathVariable Long id) {
        return Result.ok(adoptionApplyService.listFollowUps(id));
    }

    @Operation(summary = "归档结案")
    @PostMapping("/{id}/archive")
    public Result<Void> archive(@PathVariable Long id,
                                @Valid @RequestBody(required = false) ArchiveUpdateDTO body) {
        String note = body != null ? body.getNote() : null;
        String archiveResult = body != null ? body.getArchiveResult() : null;
        adoptionApplyService.archiveAdoption(id, note, archiveResult);
        return Result.ok();
    }

}
