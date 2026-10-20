package com.strayanimal.common;

import com.strayanimal.common.constant.ErrorCode;
import com.strayanimal.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * 验证码服务（邮箱验证码：本地生成 + Redis 核验）。
 * <p>
 * 发送：本地生成 6 位验证码，写入 Redis（TTL=有效期），并通过 QQ 等 SMTP 发送；
 * 核验：与 Redis 比对，成功后删除（一次性有效）。
 * </p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class VerificationCodeService {

    private final RedisService redisService;
    private final EmailService emailService;

    /** 发送冷却前缀（防刷） */
    private static final String COOLDOWN_PREFIX = "email:cooldown:";

    /** 验证码存储前缀 */
    private static final String CODE_PREFIX = "email:code:";

    /** 验证码失败次数前缀 */
    private static final String FAIL_PREFIX = "email:fail:";

    /** 发送冷却时长（秒） */
    private static final long COOLDOWN_TTL_SECONDS = 60;

    /** 验证码有效期（秒） */
    private static final long CODE_TTL_SECONDS = 300;

    /** 最大校验失败次数 */
    private static final int MAX_FAIL_TIMES = 5;

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 发送邮箱验证码。
     */
    public void sendVerificationCode(String email) {
        String cooldownKey = COOLDOWN_PREFIX + email;
        if (redisService.hasKey(cooldownKey)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "发送过于频繁，请稍后再试");
        }
        String code = generateCode(6);
        // 发送失败不占用冷却与验证码，便于重试
        emailService.sendVerificationCode(email, code);
        redisService.set(CODE_PREFIX + email, code, CODE_TTL_SECONDS);
        redisService.delete(FAIL_PREFIX + email);
        redisService.set(cooldownKey, "1", COOLDOWN_TTL_SECONDS);
        log.info("邮箱验证码已下发: email={}", email);
    }

    /**
     * 校验验证码（一次性有效）。
     */
    public boolean verify(String email, String code) {
        String failKey = FAIL_PREFIX + email;
        String saved = redisService.get(CODE_PREFIX + email);
        if (saved == null) {
            log.warn("验证码不存在或已过期: email={}", email);
            return false;
        }
        if (!saved.equals(code == null ? "" : code.trim())) {
            int fails = incrFail(failKey);
            log.warn("验证码错误: email={}, fails={}", email, fails);
            if (fails >= MAX_FAIL_TIMES) {
                redisService.delete(CODE_PREFIX + email);
                redisService.delete(failKey);
                log.warn("验证码错误次数过多已作废: email={}", email);
            }
            return false;
        }
        redisService.delete(CODE_PREFIX + email);
        redisService.delete(failKey);
        return true;
    }

    private String generateCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }

    private int incrFail(String key) {
        String v = redisService.get(key);
        int n = 1;
        if (v != null) {
            try {
                n = Integer.parseInt(v) + 1;
            } catch (NumberFormatException ignored) {
                n = 1;
            }
        }
        redisService.set(key, String.valueOf(n), CODE_TTL_SECONDS);
        return n;
    }
}
