package com.strayanimal.controller.user;

import com.strayanimal.common.Result;
import com.strayanimal.service.SystemConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 系统配置公开接口
 */
@Tag(name = "系统配置（公开）")
@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
public class ConfigController {

    private final SystemConfigService systemConfigService;

    @Operation(summary = "获取所有公开配置")
    @GetMapping("/all")
    public Result<Map<String, String>> getAllConfig() {
        Map<String, String> configMap = systemConfigService.getAllConfigMap();
        return Result.ok(configMap);
    }
}
