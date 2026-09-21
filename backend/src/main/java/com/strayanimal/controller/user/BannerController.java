package com.strayanimal.controller.user;

import com.strayanimal.common.Result;
import com.strayanimal.entity.Banner;
import com.strayanimal.service.BannerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 轮播图公开接口
 */
@Tag(name = "轮播图（公开）")
@RestController
@RequestMapping("/api/banners")
@RequiredArgsConstructor
public class BannerController {

    private final BannerService bannerService;

    @Operation(summary = "获取启用的轮播图列表")
    @GetMapping
    public Result<List<Banner>> list(@RequestParam(defaultValue = "home") String position) {
        List<Banner> list = bannerService.getEnabledList(position);
        return Result.ok(list);
    }
}
