package com.strayanimal.controller.user;

import com.strayanimal.common.constant.ErrorCode;

import com.strayanimal.common.constant.NewsStatus;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.NewsPageQuery;
import com.strayanimal.entity.News;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.service.NewsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 资讯公开接口（H5 / PC 用户端共用，无需登录）
 */
@Tag(name = "资讯浏览（公开）")
@RestController
@RequestMapping("/api/public/news")
@RequiredArgsConstructor
public class NewsController {

    private final NewsService newsService;

    @Operation(summary = "资讯列表（仅已发布）")
    @GetMapping
    public Result<PageResult<News>> list(@Valid NewsPageQuery query) {
        Page<News> page = newsService.queryPage(query, true);
        return Result.ok(PageResult.of(page));
    }

    @Operation(summary = "资讯详情")
    @GetMapping("/{id}")
    public Result<News> detail(@PathVariable Long id) {
        News news = newsService.getById(id);
        if (news == null || !NewsStatus.PUBLISHED.equals(news.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "资讯不存在");
        }
        return Result.ok(news);
    }
}