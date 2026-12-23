package com.strayanimal.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;

/**
 * 批量更新系统配置请求（key 白名单由 Service 层校验）
 */
@Data
public class BatchConfigUpdateDTO {

    @NotEmpty(message = "配置不能为空")
    private Map<String, String> configs;
}
