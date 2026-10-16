package com.strayanimal.controller.user;

import com.strayanimal.common.Result;
import com.strayanimal.service.SystemConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 系统配置公开接口（仅暴露展示类配置）
 */
@Tag(name = "系统配置（公开）")
@RestController
@RequestMapping("/api/config")
@RequiredArgsConstructor
public class ConfigController {

    private final SystemConfigService systemConfigService;

    @Operation(summary = "获取公开配置")
    @GetMapping("/all")
    public Result<Map<String, String>> getAllConfig() {
        return Result.ok(systemConfigService.getPublicConfigMap());
    }

    @Operation(summary = "获取用户协议/隐私政策")
    @GetMapping("/agreement/{type}")
    public Result<String> getAgreement(@PathVariable String type) {
        return Result.ok(systemConfigService.getAgreementContent(type));
    }
}
