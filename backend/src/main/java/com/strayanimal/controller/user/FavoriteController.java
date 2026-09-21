package com.strayanimal.controller.user;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.Result;
import com.strayanimal.dto.FavoriteAddDTO;
import com.strayanimal.dto.FavoriteVO;
import com.strayanimal.security.SecurityUtil;
import com.strayanimal.service.FavoriteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "收藏接口")
@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
@RequireRole({"USER", "ADMIN", "SUPER_ADMIN"})
public class FavoriteController {

    private final FavoriteService favoriteService;

    @Operation(summary = "添加收藏")
    @PostMapping
    public Result<Void> add(@Valid @RequestBody FavoriteAddDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        favoriteService.add(userId, dto.getAnimalId());
        return Result.ok();
    }

    @Operation(summary = "取消收藏")
    @DeleteMapping("/{animalId}")
    public Result<Void> remove(@PathVariable Long animalId) {
        Long userId = SecurityUtil.getCurrentUserId();
        favoriteService.remove(userId, animalId);
        return Result.ok();
    }

    @Operation(summary = "我的收藏分页")
    @GetMapping
    public Result<Page<FavoriteVO>> myFavorites(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.ok(favoriteService.queryMyPage(userId, page, size));
    }

    @Operation(summary = "查询是否已收藏")
    @GetMapping("/status/{animalId}")
    public Result<Boolean> status(@PathVariable Long animalId) {
        Long userId = SecurityUtil.getCurrentUserId();
        return Result.ok(favoriteService.isFavorite(userId, animalId));
    }
}
