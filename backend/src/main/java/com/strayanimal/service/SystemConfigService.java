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
     * 更新单个配置（不存在则插入，upsert 语义）
     */
    void updateConfig(String key, String value);

    /**
     * 批量更新配置（upsert 语义）。
     *
     * @return 更新结果明细：{"updatedKeys": [已更新键], "insertedKeys": [新增键]}
     */
    Map<String, Object> batchUpdateConfig(Map<String, String> configs);

    /**
     * 获取全部配置列表
     */
    List<SystemConfig> getAllConfigList();
}
