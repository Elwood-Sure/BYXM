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
     * 仅返回可公开的配置（站点展示类），供匿名接口使用
     */
    Map<String, String> getPublicConfigMap();

    /**
     * 用户协议/隐私政策正文；type 为 user|privacy，无配置返回 null
     */
    String getAgreementContent(String type);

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
