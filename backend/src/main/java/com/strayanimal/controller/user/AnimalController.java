package com.strayanimal.controller.user;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.AnimalPageQuery;
import com.strayanimal.entity.Animal;
import com.strayanimal.service.AnimalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "动物接口（用户端）")
@RestController
@RequestMapping("/api/animals")
@RequiredArgsConstructor
public class AnimalController {

    private final AnimalService animalService;

    @Operation(summary = "动物列表（公开）")
    @GetMapping
    public Result<PageResult<Animal>> list(@Valid AnimalPageQuery query) {
        // 公开列表：按 status 筛选（全部/待领养/已领养），由前端 tab 传入
        Page<Animal> page = animalService.queryPublicPage(query);
        return Result.ok(PageResult.of(page));
    }

    @Operation(summary = "动物详情（公开）")
    @GetMapping("/{id}")
    public Result<Animal> detail(@PathVariable Long id) {
        return Result.ok(animalService.getPublicDetail(id));
    }
}