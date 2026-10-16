package com.strayanimal.common;

import com.strayanimal.common.constant.ErrorCode;
import com.strayanimal.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 验证码服务（验证码由阿里云「号码认证-短信认证」动态生成与核验）。
 * <p>
 * 发送：调用阿里云 SendSmsVerifyCode 动态生成验证码并下发短信，本地不再生成/存储验证码明文，
 * 仅保留 60 秒发送冷却键（防刷）。
 * 核验：调用阿里云 CheckSmsVerifyCode 核验，验证码一次性有效（有效性与作废由阿里云侧管理，
 * 本地无需再维护失败计数与作废逻辑）。
 * </p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class VerificationCodeService {

    private final RedisService redisService;
    private final SmsService smsService;

    /** 发送冷却前缀（防刷） */
    private static final String COOLDOWN_PREFIX = "sms:cooldown:";

    /** 发送冷却时长（秒），60 秒 */
    private static final long COOLDOWN_TTL_SECONDS = 60;

    /**
     * 发送短信验证码（验证码由阿里云动态生成并下发，本地不保存明文）。
     *
     * @param phone 手机号（作为 key 维度）
     * @throws BusinessException 60 秒冷却期内重复发送 / 短信发送失败
     */
    public void sendVerificationCode(String phone) {
        String cooldownKey = COOLDOWN_PREFIX + phone;
        if (redisService.hasKey(cooldownKey)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "发送过于频繁，请稍后再试");
        }
        // 真实下发短信（验证码由阿里云动态生成）；发送失败抛异常，不占用冷却，便于用户重试
        smsService.sendVerificationCodeSms(phone);
        redisService.set(cooldownKey, "1", COOLDOWN_TTL_SECONDS);
        log.info("短信验证码已下发: phone={}", phone);
    }

    /**
     * 校验验证码（调用阿里云 CheckSmsVerifyCode 核验，验证码一次性有效）。
     *
     * @param phone 手机号
     * @param code  用户输入的验证码
     * @return 校验是否通过
     */
    public boolean verify(String phone, String code) {
        boolean passed = smsService.verifySmsCode(phone, code);
        if (!passed) {
            log.warn("验证码核验未通过: phone={}", phone);
        }
        return passed;
    }
}