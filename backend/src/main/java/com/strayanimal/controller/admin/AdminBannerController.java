package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.LogOperation;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.StatusUpdateDTO;
import com.strayanimal.entity.Banner;
import com.strayanimal.service.BannerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 轮播图管理（管理端）
 */
@Tag(name = "轮播图管理（管理端）")
@RestController
@RequestMapping("/api/admin/banners")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminBannerController {

    private final BannerService bannerService;

    @Operation(summary = "轮播图分页列表")
    @GetMapping
    public Result<PageResult<Banner>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String position) {
        Page<Banner> result = bannerService.queryPage(page, size, status, position);
        return Result.ok(PageResult.of(result));
    }

    @Operation(summary = "轮播图详情")
    @GetMapping("/{id}")
    public Result<Banner> detail(@PathVariable Long id) {
        return Result.ok(bannerService.getById(id));
    }

    @Operation(summary = "新增轮播图")
    @PostMapping
    @LogOperation(action = "新增轮播图", targetType = "banner")
    public Result<Banner> create(@RequestBody Banner banner) {
        return Result.ok(bannerService.saveBanner(banner));
    }

    @Operation(summary = "编辑轮播图")
    @PutMapping("/{id}")
    @LogOperation(action = "编辑轮播图", targetType = "banner")
    public Result<Banner> update(@PathVariable Long id, @RequestBody Banner banner) {
        return Result.ok(bannerService.updateBanner(id, banner));
    }

    @Operation(summary = "更新轮播图状态")
    @PatchMapping("/{id}/status")
    @LogOperation(action = "更新轮播图状态", targetType = "banner")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateDTO dto) {
        bannerService.updateStatus(id, dto.getStatus());
        return Result.ok("轮播图状态更新成功", null);
    }

    @Operation(summary = "删除轮播图")
    @DeleteMapping("/{id}")
    @LogOperation(action = "删除轮播图", targetType = "banner")
    public Result<Void> remove(@PathVariable Long id) {
        bannerService.removeBanner(id);
        return Result.ok("轮播图删除成功", null);
    }
}
