package com.strayanimal.service.impl;

import com.strayanimal.common.constant.ErrorCode;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.entity.SystemConfig;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.mapper.SystemConfigMapper;
import com.strayanimal.service.SystemConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class SystemConfigServiceImpl extends ServiceImpl<SystemConfigMapper, SystemConfig> implements SystemConfigService {

    /** 公开配置 key 白名单：站点展示/协议/功能开关；其余 key 不得匿名读取 */
    private static final java.util.Set<String> PUBLIC_CONFIG_KEYS = java.util.Set.of(
            "site_name", "site_description", "default_avatar",
            "site_logo", "site_favicon",
            "contact_phone", "contact_email", "address", "icp",
            "enable_register", "adoption_notice", "rescue_notice",
            "agreement_user", "agreement_privacy",
            // 前端 about 页兼容别名
            "platformName", "siteName", "version", "description", "platformDesc",
            "contactPhone", "contactEmail", "contactAddress", "icpRecord",
            "phone", "email"
    );

    /** 管理端允许写入的 key 白名单（与设置页表单一致） */
    private static final java.util.Set<String> WRITABLE_CONFIG_KEYS = java.util.Set.of(
            "site_name", "site_description", "default_avatar",
            "site_logo", "site_favicon",
            "contact_phone", "contact_email", "address", "icp",
            "enable_register", "adoption_notice", "rescue_notice",
            "agreement_user", "agreement_privacy"
    );

    @Override
    public Map<String, String> getAllConfigMap() {
        List<SystemConfig> list = list();
        Map<String, String> map = new HashMap<>();
        for (SystemConfig config : list) {
            map.put(config.getConfigKey(), config.getConfigValue());
        }
        return map;
    }

    @Override
    public Map<String, String> getPublicConfigMap() {
        Map<String, String> all = getAllConfigMap();
        Map<String, String> pub = new HashMap<>();
        for (Map.Entry<String, String> e : all.entrySet()) {
            if (PUBLIC_CONFIG_KEYS.contains(e.getKey())) {
                pub.put(e.getKey(), e.getValue());
            }
        }
        return pub;
    }

    @Override
    public String getAgreementContent(String type) {
        String key = "privacy".equals(type) ? "agreement_privacy" : "agreement_user";
        return getConfigValue(key);
    }

    @Override
    public String getConfigValue(String key) {
        SystemConfig config = getOne(new LambdaQueryWrapper<SystemConfig>()
                .eq(SystemConfig::getConfigKey, key));
        return config != null ? config.getConfigValue() : null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateConfig(String key, String value) {
        if (key == null || key.trim().isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "配置键不能为空");
        }
        if (!WRITABLE_CONFIG_KEYS.contains(key)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的配置键: " + key);
        }
        SystemConfig config = getOne(new LambdaQueryWrapper<SystemConfig>()
                .eq(SystemConfig::getConfigKey, key));
        if (config == null) {
            // upsert：键不存在则插入，避免前后端键契约不一致导致保存失败（BL-1/DC-3）
            config = new SystemConfig();
            config.setConfigKey(key);
            config.setConfigValue(value);
            config.setConfigName(key);
            config.setConfigType("text");
            save(config);
            log.info("新增系统配置: key={}, value={}", key, value);
            return;
        }
        config.setConfigValue(value);
        updateById(config);
        log.info("更新系统配置: key={}, value={}", key, value);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchUpdateConfig(Map<String, String> configs) {
        if (configs == null || configs.isEmpty()) {
            return Map.of("updatedKeys", List.of(), "insertedKeys", List.of());
        }
        List<String> updatedKeys = new java.util.ArrayList<>();
        List<String> insertedKeys = new java.util.ArrayList<>();
        for (Map.Entry<String, String> entry : configs.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            boolean exists = getOne(new LambdaQueryWrapper<SystemConfig>()
                    .eq(SystemConfig::getConfigKey, key)) != null;
            updateConfig(key, value);
            if (exists) {
                updatedKeys.add(key);
            } else {
                insertedKeys.add(key);
            }
        }
        log.info("批量更新系统配置: updated={}, inserted={}", updatedKeys, insertedKeys);
        Map<String, Object> result = new HashMap<>();
        result.put("updatedKeys", updatedKeys);
        result.put("insertedKeys", insertedKeys);
        return result;
    }

    @Override
    public List<SystemConfig> getAllConfigList() {
        return list();
    }
}
