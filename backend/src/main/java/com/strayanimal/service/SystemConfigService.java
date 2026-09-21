package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.entity.SystemConfig;

import java.util.List;
import java.util.Map;

public interface SystemConfigService extends IService<SystemConfig> {

    /**
     * 获取所有配置（key-value map）
     */
    Map<String, String> getAllConfigMap();

    /**
     * 获取单个配置值
     */
    String getConfigValue(String key);

    /**
     * 更新单个配置
     */
    void updateConfig(String key, String value);

    /**
     * 批量更新配置
     */
    void batchUpdateConfig(Map<String, String> configs);

    /**
     * 获取全部配置列表
     */
    List<SystemConfig> getAllConfigList();
}
