package com.strayanimal.common;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis 操作封装（String 值类型）。
 * 用于：验证码存储、JWT 令牌失效管理、动物列表热点缓存。
 */
@Component
@RequiredArgsConstructor
public class RedisService {

    private final StringRedisTemplate stringRedisTemplate;

    /** 写入字符串并设置过期时间（秒） */
    public void set(String key, String value, long timeoutSeconds) {
        stringRedisTemplate.opsForValue().set(key, value, timeoutSeconds, TimeUnit.SECONDS);
    }

    /** 写入字符串，无限期（一般不要使用，仅覆盖写场景） */
    public void set(String key, String value) {
        stringRedisTemplate.opsForValue().set(key, value);
    }

    /** 读取字符串 */
    public String get(String key) {
        return stringRedisTemplate.opsForValue().get(key);
    }

    /** 判断 key 是否存在 */
    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(key));
    }

    /** 删除单个 key */
    public void delete(String key) {
        stringRedisTemplate.delete(key);
    }

    /**
     * 按通配模式删除（如 "animal:list:*"）。
     * 用于写操作后的热点缓存失效。
     */
    public void deleteByPattern(String pattern) {
        Set<String> keys = stringRedisTemplate.keys(pattern);
        if (keys != null && !keys.isEmpty()) {
            stringRedisTemplate.delete(keys);
        }
    }
}