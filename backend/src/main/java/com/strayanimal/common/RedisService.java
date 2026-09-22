package com.strayanimal.common;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Redis 操作封装（String 值类型）。
 * 用于：验证码存储、JWT 令牌失效管理、动物列表热点缓存。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisService {

    private final StringRedisTemplate stringRedisTemplate;

    /** SCAN 单批扫描/删除的 key 数量 */
    private static final int SCAN_BATCH_SIZE = 500;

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
     * <p>
     * 使用 SCAN 游标分批遍历删除，避免 KEYS 命令在大键量下的
     * O(N) 阻塞式全库扫描影响 Redis 主线程。
     */
    public void deleteByPattern(String pattern) {
        try {
            stringRedisTemplate.execute((RedisCallback<Object>) connection -> {
                long deleted = 0;
                ScanOptions scanOptions = ScanOptions.scanOptions().match(pattern).count(SCAN_BATCH_SIZE).build();
                List<byte[]> batch = new ArrayList<>(SCAN_BATCH_SIZE);
                try (Cursor<byte[]> cursor = connection.scan(scanOptions)) {
                    while (cursor.hasNext()) {
                        batch.add(cursor.next());
                        if (batch.size() >= SCAN_BATCH_SIZE) {
                            deleted += doDeleteBatch(connection, batch);
                            batch.clear();
                        }
                    }
                    if (!batch.isEmpty()) {
                        deleted += doDeleteBatch(connection, batch);
                    }
                }
                if (deleted > 0) {
                    log.info("Redis 按模式 SCAN 删除完成: pattern={}, deleted={}", pattern, deleted);
                }
                return null;
            });
        } catch (Exception e) {
            // 缓存失效失败不应阻断业务主流程，记录日志后降级（由 TTL 兜底）
            log.error("Redis 按模式 SCAN 删除异常: pattern={}, err={}", pattern, e.getMessage());
        }
    }

    /**
     * 批量删除一批 key（使用 pipeline 合并为一次网络往返）。
     */
    private long doDeleteBatch(org.springframework.data.redis.connection.RedisConnection connection, List<byte[]> keys) {
        return connection.pipeline((pipeline) -> {
            byte[][] keyArray = keys.toArray(new byte[0][]);
            pipeline.del(keyArray);
            return null;
        }) != null ? keys.size() : 0L;
    }
}