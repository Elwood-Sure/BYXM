package com.strayanimal.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.LogOperation;
import com.strayanimal.common.PageResult;
import com.strayanimal.common.Result;
import com.strayanimal.dto.BatchOperationDTO;
import com.strayanimal.dto.NewsPageQuery;
import com.strayanimal.dto.NewsSaveDTO;
import com.strayanimal.dto.StatusUpdateDTO;
import com.strayanimal.entity.News;
import com.strayanimal.service.ExportService;
import com.strayanimal.service.NewsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 资讯管理（管理端）
 */
@Tag(name = "资讯管理（管理端）")
@RestController
@RequestMapping("/api/admin/news")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminNewsController {

    private final NewsService newsService;
    private final ExportService exportService;

    @Operation(summary = "资讯列表")
    @GetMapping
    public Result<PageResult<News>> list(@Valid NewsPageQuery query) {
        Page<News> page = newsService.queryPage(query, false);
        return Result.ok(PageResult.of(page));
    }

    @Operation(summary = "资讯详情")
    @GetMapping("/{id}")
    public Result<News> detail(@PathVariable Long id) {
        return Result.ok(newsService.getById(id));
    }

    @Operation(summary = "新增资讯")
    @PostMapping
    @LogOperation(action = "发布资讯", targetType = "news")
    public Result<News> create(@Valid @RequestBody NewsSaveDTO dto) {
        return Result.ok(newsService.saveNews(dto));
    }

    @Operation(summary = "编辑资讯")
    @PutMapping("/{id}")
    @LogOperation(action = "发布资讯", targetType = "news")
    public Result<News> update(@PathVariable Long id, @Valid @RequestBody NewsSaveDTO dto) {
        return Result.ok(newsService.updateNews(id, dto));
    }

    @Operation(summary = "上架/下架资讯")
    @PatchMapping("/{id}/status")
    @LogOperation(action = "发布资讯", targetType = "news")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateDTO dto) {
        newsService.updateStatus(id, dto.getStatus());
        return Result.ok("资讯状态更新成功", null);
    }

    @Operation(summary = "删除资讯")
    @DeleteMapping("/{id}")
    @LogOperation(action = "发布资讯", targetType = "news")
    public Result<Void> remove(@PathVariable Long id) {
        newsService.deleteNews(id);
        return Result.ok("资讯删除成功", null);
    }

    @Operation(summary = "批量删除资讯")
    @PostMapping("/batch/remove")
    @LogOperation(action = "批量删除资讯", targetType = "news")
    public Result<Void> batchRemove(@Valid @RequestBody BatchOperationDTO dto) {
        newsService.batchRemove(dto.getIds());
        return Result.ok();
    }

    @Operation(summary = "批量更新资讯状态")
    @PostMapping("/batch/status")
    @LogOperation(action = "批量更新资讯状态", targetType = "news")
    public Result<Void> batchUpdateStatus(@Valid @RequestBody BatchOperationDTO dto) {
        newsService.batchUpdateStatus(dto.getIds(), dto.getStatus());
        return Result.ok();
    }

    @Operation(summary = "导出资讯")
    @GetMapping("/export")
    public void export(@Valid NewsPageQuery query,
                       @RequestParam(required = false) java.time.LocalDateTime startTime,
                       @RequestParam(required = false) java.time.LocalDateTime endTime,
                       HttpServletResponse response) {
        exportService.exportNews(response, query, startTime, endTime);
    }
}
