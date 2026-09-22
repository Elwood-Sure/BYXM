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
