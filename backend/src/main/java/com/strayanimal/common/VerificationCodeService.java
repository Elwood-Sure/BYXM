package com.strayanimal.common;

import com.strayanimal.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * 验证码服务（基于 Redis 存储）。
 * <p>
 * 用途：注册/登录短信验证码的生成、存储（含过期时间）与校验。
 * 验证码 5 分钟内有效、单接口 60 秒内禁止重复发送，校验通过后立即作废（防止重放）。
 * 前端当前无验证码输入框，不影响现有注册/登录流程；注册/登录接口校验为可选开启。
 */
@Component
@RequiredArgsConstructor
public class VerificationCodeService {

    private final RedisService redisService;

    /** 验证码前缀 */
    private static final String CODE_PREFIX = "sms:code:";

    /** 发送冷却前缀（防刷） */
    private static final String COOLDOWN_PREFIX = "sms:cooldown:";

    /** 验证码有效时长（秒），5 分钟 */
    private static final long CODE_TTL_SECONDS = 300;

    /** 发送冷却时长（秒），60 秒 */
    private static final long COOLDOWN_TTL_SECONDS = 60;

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 生成 6 位数字验证码并写入 Redis。
     *
     * @param phone 手机号（作为 key 维度）
     * @return 生成的验证码
     * @throws BusinessException 60 秒冷却期内重复发送
     */
    public String sendVerificationCode(String phone) {
        String cooldownKey = COOLDOWN_PREFIX + phone;
        if (redisService.hasKey(cooldownKey)) {
            throw new BusinessException(400, "发送过于频繁，请稍后再试");
        }
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        redisService.set(CODE_PREFIX + phone, code, CODE_TTL_SECONDS);
        redisService.set(cooldownKey, "1", COOLDOWN_TTL_SECONDS);
        // 生产环境应通过短信通道发送；本项目为演示，直接返回便于联调
        return code;
    }

    /**
     * 校验验证码。
     *
     * @param phone 手机号
     * @param code  用户输入的验证码
     * @return 校验是否通过（通过后验证码自动作废）
     */
    public boolean verify(String phone, String code) {
        String key = CODE_PREFIX + phone;
        String saved = redisService.get(key);
        if (saved == null || !saved.equals(code)) {
            return false;
        }
        // 校验通过立即作废，防止重放
        redisService.delete(key);
        return true;
    }
}