package com.strayanimal.controller.user;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.VolunteerApplyDTO;
import com.strayanimal.entity.VolunteerApply;
import com.strayanimal.service.VolunteerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "志愿者招募（用户端）")
@RestController
@RequestMapping("/api/volunteers")
@RequiredArgsConstructor
@RequireRole({"USER", "ADMIN", "SUPER_ADMIN"})
public class VolunteerController {

    private final VolunteerService volunteerService;

    @Operation(summary = "志愿者报名")
    @PostMapping("/apply")
    public Result<Void> apply(@Valid @RequestBody VolunteerApplyDTO dto) {
        VolunteerApply apply = new VolunteerApply();
        apply.setName(dto.getName());
        apply.setPhone(dto.getPhone());
        apply.setEmail(dto.getEmail());
        apply.setType(dto.getType());
        apply.setAvailableTime(dto.getAvailableTime());
        apply.setMessage(dto.getMessage());
        volunteerService.apply(apply);
        return Result.ok();
    }

    @Operation(summary = "我的报名")
    @GetMapping("/my")
    public Result<PageResult<VolunteerApply>> my(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return Result.ok(PageResult.of(volunteerService.queryMyPage(page, size)));
    }
}
