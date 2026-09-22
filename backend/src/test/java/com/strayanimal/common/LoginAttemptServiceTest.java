package com.strayanimal.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CQ-5：认证与权限 —— 登录失败计数与锁定逻辑单元测试
 * <p>覆盖 SEC-2（P1 已实现）的核心行为：失败累计、达到阈值触发锁定、锁定后 isLocked 为 true。</p>
 */
@ExtendWith(MockitoExtension.class)
class LoginAttemptServiceTest {

    @Mock
    private RedisService redisService;

    @InjectMocks
    private LoginAttemptService loginAttemptService;

    private static final String USERNAME = "alice";
    private static final String IP = "127.0.0.1";
    private static final int MAX_FAIL_TIMES = 5;
    private static final long LOCK_SECONDS = 600L;
    private static final long FAIL_TTL_SECONDS = 600L;

    @Test
    @DisplayName("未锁定时 isLocked 返回 false")
    void isLocked_shouldReturnFalse_whenNotLocked() {
        when(redisService.hasKey(anyString())).thenReturn(false);
        assertFalse(loginAttemptService.isLocked(USERNAME, IP));
    }

    @Test
    @DisplayName("已锁定时 isLocked 返回 true")
    void isLocked_shouldReturnTrue_whenLocked() {
        when(redisService.hasKey(anyString())).thenReturn(true);
        assertTrue(loginAttemptService.isLocked(USERNAME, IP));
    }

    @Test
    @DisplayName("首次失败记录剩余次数为 MAX-1，不触发锁定")
    void recordFailure_firstFailure_shouldNotLock() {
        when(redisService.get(anyString())).thenReturn(null);
        int remain = loginAttemptService.recordFailure(USERNAME, IP);
        org.junit.jupiter.api.Assertions.assertEquals(MAX_FAIL_TIMES - 1, remain);
        // 仅写入 1 次失败计数（值为 "1"）；若误触发锁定会再写 1 次 lock key
        verify(redisService, times(1)).set(anyString(), eq("1"), eq(600L));
        verify(redisService, never()).delete(anyString());
    }

    @Test
    @DisplayName("连续失败达到阈值后触发锁定并清除计数")
    void recordFailure_reachThreshold_shouldLock() {
        // 前 4 次失败：本次为第 5 次
        when(redisService.get(anyString())).thenReturn("4");
        int remain = loginAttemptService.recordFailure(USERNAME, IP);
        org.junit.jupiter.api.Assertions.assertEquals(0, remain);
        // 先写失败计数（值为 "5"），再写 lock key（值为 "1"），最后删除计数 key
        verify(redisService).set(anyString(), eq("5"), eq(FAIL_TTL_SECONDS));
        verify(redisService).set(anyString(), eq("1"), eq(LOCK_SECONDS));
        verify(redisService).delete(anyString());
    }

    @Test
    @DisplayName("失败计数解析异常按首次失败处理，不中断流程")
    void recordFailure_invalidStoredValue_shouldTreatAsFirst() {
        when(redisService.get(anyString())).thenReturn("abc");
        int remain = loginAttemptService.recordFailure(USERNAME, IP);
        org.junit.jupiter.api.Assertions.assertEquals(MAX_FAIL_TIMES - 1, remain);
        verify(redisService).set(anyString(), eq("1"), anyLong());
    }
}
