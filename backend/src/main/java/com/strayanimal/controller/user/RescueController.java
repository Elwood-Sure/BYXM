package com.strayanimal.controller.user;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.RescueReportDTO;
import com.strayanimal.entity.RescueReport;
import com.strayanimal.service.RescueReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "救助接口（用户端）")
@RestController
@RequestMapping("/api/rescue")
@RequiredArgsConstructor
@RequireRole({"USER", "ADMIN", "SUPER_ADMIN"})
public class RescueController {

    private final RescueReportService rescueReportService;

    @Operation(summary = "救助上报")
    @PostMapping("/report")
    public Result<Void> report(@Valid @RequestBody RescueReportDTO dto) {
        rescueReportService.report(dto.getLocation(), dto.getDescription(), dto.getImages(), dto.getAnimalCount(), dto.getLng(), dto.getLat());
        return Result.ok();
    }

    @Operation(summary = "我的救助记录")
    @GetMapping("/my")
    public Result<PageResult<RescueReport>> my(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<RescueReport> result = rescueReportService.queryMyPage(page, size);
        return Result.ok(PageResult.of(result));
    }

    @Operation(summary = "救助详情")
    @GetMapping("/{id}")
    public Result<RescueReport> detail(@PathVariable Long id) {
        return Result.ok(rescueReportService.getMyDetail(id));
    }
}
