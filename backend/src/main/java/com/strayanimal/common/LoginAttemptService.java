package com.strayanimal.common;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 登录失败计数与短时锁定服务（基于 Redis，按账号 + IP 维度）。
 * <p>
 * 安全加固（SEC-2）：连续登录失败达到阈值后，锁定该账号 + IP 组合一段
 * 时间，防止密码撞库与暴力破解。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginAttemptService {

    private final RedisService redisService;
    private final StringRedisTemplate redisTemplate;

    /** 失败计数 Redis 前缀 */
    private static final String FAIL_PREFIX = "login:fail:";

    /** 锁定标记 Redis 前缀 */
    private static final String LOCK_PREFIX = "login:lock:";

    /** 最大连续失败次数 */
    private static final int MAX_FAIL_TIMES = 5;

    /** 失败计数有效期（秒），与锁定时间一致 */
    private static final long FAIL_TTL_SECONDS = 600;

    /** 锁定时间（秒），10 分钟 */
    private static final long LOCK_SECONDS = 600;

    /**
     * 判断指定账号 + IP 是否已被锁定。
     */
    public boolean isLocked(String username, String ip) {
        return redisService.hasKey(buildLockKey(username, ip));
    }

    /**
     * 记录一次登录失败（INCR 原子递增）。
     *
     * @return 剩余可尝试次数；若返回 0 表示本次已触发锁定
     */
    public int recordFailure(String username, String ip) {
        String failKey = buildFailKey(username, ip);
        Long times = redisTemplate.opsForValue().increment(failKey);
        if (times != null && times == 1L) {
            redisTemplate.expire(failKey, FAIL_TTL_SECONDS, TimeUnit.SECONDS);
        }
        int count = times == null ? MAX_FAIL_TIMES : times.intValue();
        int remain = MAX_FAIL_TIMES - count;
        if (count >= MAX_FAIL_TIMES) {
            redisService.set(buildLockKey(username, ip), "1", LOCK_SECONDS);
            redisService.delete(failKey);
            log.warn("登录失败次数过多，已触发锁定: username={}, ip={}", username, ip);
            return 0;
        }
        return Math.max(remain, 0);
    }

    /**
     * 登录成功后清除失败计数与锁定标记。
     */
    public void clearFailures(String username, String ip) {
        redisService.delete(buildFailKey(username, ip));
        redisService.delete(buildLockKey(username, ip));
    }

    private String buildFailKey(String username, String ip) {
        return FAIL_PREFIX + username + ":" + ip;
    }

    private String buildLockKey(String username, String ip) {
        return LOCK_PREFIX + username + ":" + ip;
    }
}
