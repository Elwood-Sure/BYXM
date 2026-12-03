package com.strayanimal.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CQ-5：认证与权限 —— 登录失败计数与锁定逻辑单元测试
 * <p>覆盖 SEC-2（P1 已实现）的核心行为：失败累计、达到阈值触发锁定、锁定后 isLocked 为 true。</p>
 * <p>实现已改为基于 StringRedisTemplate 的 INCR 原子递增，测试同步按 INCR 语义验证。</p>
 */
@ExtendWith(MockitoExtension.class)
class LoginAttemptServiceTest {

    @Mock
    private RedisService redisService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private LoginAttemptService loginAttemptService;

    private static final String USERNAME = "alice";
    private static final String IP = "127.0.0.1";
    private static final String FAIL_KEY = "login:fail:alice:127.0.0.1";
    private static final String LOCK_KEY = "login:lock:alice:127.0.0.1";
    private static final int MAX_FAIL_TIMES = 5;
    private static final long LOCK_SECONDS = 600L;

    @BeforeEach
    void setUp() {
        loginAttemptService = new LoginAttemptService(redisService, redisTemplate);
    }

    @Test
    @DisplayName("未锁定时 isLocked 返回 false")
    void isLocked_shouldReturnFalse_whenNotLocked() {
        when(redisService.hasKey(LOCK_KEY)).thenReturn(false);
        assertFalse(loginAttemptService.isLocked(USERNAME, IP));
    }

    @Test
    @DisplayName("已锁定时 isLocked 返回 true")
    void isLocked_shouldReturnTrue_whenLocked() {
        when(redisService.hasKey(LOCK_KEY)).thenReturn(true);
        assertTrue(loginAttemptService.isLocked(USERNAME, IP));
    }

    @Test
    @DisplayName("首次失败记录剩余次数为 MAX-1，不触发锁定")
    void recordFailure_firstFailure_shouldNotLock() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(FAIL_KEY)).thenReturn(1L);

        int remain = loginAttemptService.recordFailure(USERNAME, IP);

        assertEquals(MAX_FAIL_TIMES - 1, remain);
        // 首次写入失败计数时设置 TTL，不写 lock key，也不删除计数
        verify(redisTemplate).expire(FAIL_KEY, LOCK_SECONDS, TimeUnit.SECONDS);
        verify(redisService, never()).set(anyString(), anyString(), anyLong());
        verify(redisService, never()).delete(anyString());
    }

    @Test
    @DisplayName("连续失败达到阈值后触发锁定并清除计数")
    void recordFailure_reachThreshold_shouldLock() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        // 本次为第 5 次失败
        when(valueOperations.increment(FAIL_KEY)).thenReturn(5L);

        int remain = loginAttemptService.recordFailure(USERNAME, IP);

        assertEquals(0, remain);
        // 达到阈值：写 lock key，删除失败计数 key
        verify(redisService).set(LOCK_KEY, "1", LOCK_SECONDS);
        verify(redisService).delete(FAIL_KEY);
    }

    @Test
    @DisplayName("INCR 返回 null（Redis 异常）时按达到上限处理并锁定")
    void recordFailure_incrementReturnsNull_shouldLock() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(FAIL_KEY)).thenReturn(null);

        int remain = loginAttemptService.recordFailure(USERNAME, IP);

        assertEquals(0, remain);
        verify(redisService).set(LOCK_KEY, "1", LOCK_SECONDS);
        verify(redisService).delete(FAIL_KEY);
    }
}
