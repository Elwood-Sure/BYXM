package com.strayanimal.controller.admin;

import com.strayanimal.annotation.RequireRole;
import com.strayanimal.common.LogOperation;
import com.strayanimal.common.Result;
import com.strayanimal.dto.BatchConfigUpdateDTO;
import com.strayanimal.dto.ConfigUpdateDTO;
import com.strayanimal.entity.SystemConfig;
import com.strayanimal.service.SystemConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 系统配置管理（管理端）
 */
@Tag(name = "系统配置管理（管理端）")
@RestController
@RequestMapping("/api/admin/config")
@RequiredArgsConstructor
@RequireRole({"ADMIN", "SUPER_ADMIN"})
public class AdminConfigController {

    private final SystemConfigService systemConfigService;

    @Operation(summary = "获取全部配置列表")
    @GetMapping("/list")
    public Result<List<SystemConfig>> list() {
        List<SystemConfig> list = systemConfigService.getAllConfigList();
        return Result.ok(list);
    }

    @Operation(summary = "更新单个配置")
    @PutMapping("/{key}")
    @LogOperation(action = "更新系统配置", targetType = "config")
    public Result<Void> updateConfig(@PathVariable String key,
                                     @Valid @RequestBody ConfigUpdateDTO body) {
        systemConfigService.updateConfig(key, body.getValue());
        return Result.ok("配置更新成功", null);
    }

    @Operation(summary = "批量更新配置")
    @PostMapping("/batch")
    @LogOperation(action = "批量更新系统配置", targetType = "config")
    public Result<Map<String, Object>> batchUpdateConfig(@Valid @RequestBody BatchConfigUpdateDTO body) {
        Map<String, Object> result = systemConfigService.batchUpdateConfig(body.getConfigs());
        return Result.ok(result);
    }
}
