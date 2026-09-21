package com.strayanimal.service.impl;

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
        SystemConfig config = getOne(new LambdaQueryWrapper<SystemConfig>()
                .eq(SystemConfig::getConfigKey, key));
        if (config == null) {
            throw new BusinessException(404, "配置项不存在: " + key);
        }
        config.setConfigValue(value);
        updateById(config);
        log.info("更新系统配置: key={}, value={}", key, value);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateConfig(Map<String, String> configs) {
        if (configs == null || configs.isEmpty()) {
            return;
        }
        for (Map.Entry<String, String> entry : configs.entrySet()) {
            updateConfig(entry.getKey(), entry.getValue());
        }
        log.info("批量更新系统配置: count={}", configs.size());
    }

    @Override
    public List<SystemConfig> getAllConfigList() {
        return list();
    }
}
