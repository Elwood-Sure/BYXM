package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.LogOperation;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.ReviewDTO;
import com.strayanimal.entity.VolunteerApply;
import com.strayanimal.service.VolunteerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "志愿者管理（管理端）")
@RestController
@RequestMapping("/api/admin/volunteers")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminVolunteerController {

    private final VolunteerService volunteerService;

    @Operation(summary = "报名列表")
    @GetMapping
    public Result<PageResult<VolunteerApply>> list(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) String status) {
        return Result.ok(PageResult.of(volunteerService.queryAdminPage(page, size, status)));
    }

    @Operation(summary = "审核报名")
    @PutMapping("/{id}/review")
    @LogOperation(action = "审核志愿者", targetType = "volunteer")
    public Result<Void> review(@PathVariable Long id, @Valid @RequestBody ReviewDTO body) {
        volunteerService.review(id, body.getStatus(), body.getComment());
        return Result.ok();
    }
}
