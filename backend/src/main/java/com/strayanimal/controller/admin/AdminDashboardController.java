package com.strayanimal.controller.admin;

import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.Result;
import com.strayanimal.dto.DashboardStatsDTO;
import com.strayanimal.service.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据看板（管理端）
 */
@Tag(name = "数据看板（管理端）")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminDashboardController {

    private final StatisticsService statisticsService;

    @Operation(summary = "看板统计概览")
    @GetMapping("/dashboard/stats")
    public Result<DashboardStatsDTO> stats() {
        return Result.ok(statisticsService.getDashboardStats());
    }

    @Operation(summary = "统计数据（别名接口）")
    @GetMapping("/statistics")
    public Result<DashboardStatsDTO> statistics() {
        return Result.ok(statisticsService.getDashboardStats());
    }
}