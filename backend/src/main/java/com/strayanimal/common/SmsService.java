package com.strayanimal.common;

import com.aliyun.dypnsapi20170525.Client;
import com.aliyun.dypnsapi20170525.models.CheckSmsVerifyCodeRequest;
import com.aliyun.dypnsapi20170525.models.CheckSmsVerifyCodeResponse;
import com.aliyun.dypnsapi20170525.models.CheckSmsVerifyCodeResponseBody;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeRequest;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeResponse;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeResponseBody;
import com.aliyun.teaopenapi.models.Config;
import com.strayanimal.common.constant.ErrorCode;
import com.strayanimal.config.SmsProperties;
import com.strayanimal.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * 阿里云「号码认证-短信认证」服务。
 * <p>
 * 调用 dypnsapi20170525 的 SendSmsVerifyCode 由阿里云动态生成验证码并下发短信，
 * 通过 CheckSmsVerifyCode 核验用户输入的验证码。
 * 使用短信认证服务赠送的签名「恒创联众」与模板 100001。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SmsService {

    private final SmsProperties smsProperties;

    /** 阿里云返回成功标识 */
    private static final String ALIYUN_SUCCESS_CODE = "OK";

    /** 模板参数：code 使用 ##code## 占位符，表示验证码由阿里云动态生成 */
    private static final String TEMPLATE_PARAM_CODE_PLACEHOLDER = "##code##";

    /** 模板参数：有效期（分钟） */
    private static final String TEMPLATE_PARAM_MIN_KEY = "min";

    private static final String TEMPLATE_PARAM_MIN_VALUE = "5";

    /** CheckSmsVerifyCode 返回 verifyResult 为 "true" 表示核验通过 */
    private static final String VERIFY_RESULT_TRUE = "true";

    /**
     * 发送短信验证码（验证码由阿里云动态生成并下发，服务端不感知明文）。
     *
     * @param phone 接收短信的手机号
     * @throws BusinessException 配置缺失 / 调用失败 / 阿里云返回失败时抛出
     */
    public void sendVerificationCodeSms(String phone) {
        if (!StringUtils.hasText(smsProperties.getAccessKeyId())
                || !StringUtils.hasText(smsProperties.getAccessKeySecret())) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "短信通道未配置，请先配置阿里云 AccessKey");
        }
        if (!StringUtils.hasText(smsProperties.getSignName())
                || !StringUtils.hasText(smsProperties.getTemplateCode())) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "短信签名或模板未配置，无法发送验证码");
        }

        try {
            Client client = createClient();
            SendSmsVerifyCodeRequest request = new SendSmsVerifyCodeRequest()
                    .setPhoneNumber(phone)
                    .setSignName(smsProperties.getSignName())
                    .setTemplateCode(smsProperties.getTemplateCode())
                    .setTemplateParam(toTemplateParamJson())
                    .setCodeLength(smsProperties.getCodeLength())
                    .setValidTime(smsProperties.getValidTime());
            if (StringUtils.hasText(smsProperties.getSchemeName())) {
                request.setSchemeName(smsProperties.getSchemeName());
            }

            SendSmsVerifyCodeResponse response = client.sendSmsVerifyCode(request);
            SendSmsVerifyCodeResponseBody body = response.getBody();
            if (body == null) {
                throw new BusinessException(ErrorCode.SERVER_ERROR, "短信发送失败：阿里云无响应");
            }
            if (!ALIYUN_SUCCESS_CODE.equals(body.getCode())) {
                log.error("短信发送失败: phone={}, code={}, message={}",
                        phone, body.getCode(), body.getMessage());
                throw new BusinessException(ErrorCode.SERVER_ERROR,
                        "短信发送失败：" + (body.getMessage() != null ? body.getMessage() : "未知错误"));
            }
            String bizId = body.getModel() != null ? body.getModel().getBizId() : null;
            log.info("短信验证码发送成功: phone={}, bizId={}", phone, bizId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("短信发送异常: phone={}", phone, e);
            throw new BusinessException(ErrorCode.SERVER_ERROR, "短信发送异常，请稍后再试");
        }
    }

    /**
     * 核验短信验证码（调用阿里云 CheckSmsVerifyCode）。
     *
     * @param phone 手机号
     * @param code  用户输入的验证码
     * @return 核验是否通过（响应 Code==OK 且 VerifyResult==true）
     * @throws BusinessException 配置缺失 / 调用异常时抛出
     */
    public boolean verifySmsCode(String phone, String code) {
        if (!StringUtils.hasText(smsProperties.getAccessKeyId())
                || !StringUtils.hasText(smsProperties.getAccessKeySecret())) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "短信通道未配置，请先配置阿里云 AccessKey");
        }
        try {
            Client client = createClient();
            CheckSmsVerifyCodeRequest request = new CheckSmsVerifyCodeRequest()
                    .setPhoneNumber(phone)
                    .setVerifyCode(code);
            if (StringUtils.hasText(smsProperties.getSchemeName())) {
                request.setSchemeName(smsProperties.getSchemeName());
            }

            CheckSmsVerifyCodeResponse response = client.checkSmsVerifyCode(request);
            CheckSmsVerifyCodeResponseBody body = response.getBody();
            if (body == null) {
                throw new BusinessException(ErrorCode.SERVER_ERROR, "验证码核验失败：阿里云无响应");
            }
            boolean passed = ALIYUN_SUCCESS_CODE.equals(body.getCode())
                    && body.getModel() != null
                    && VERIFY_RESULT_TRUE.equals(body.getModel().getVerifyResult());
            log.info("验证码核验完成: phone={}, code={}, message={}, verifyResult={}",
                    phone, body.getCode(), body.getMessage(),
                    body.getModel() != null ? body.getModel().getVerifyResult() : null);
            return passed;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("验证码核验异常: phone={}", phone, e);
            throw new BusinessException(ErrorCode.SERVER_ERROR, "验证码核验异常，请稍后再试");
        }
    }

    /**
     * 构造阿里云号码认证客户端（新版 Tea SDK）。
     */
    private Client createClient() throws Exception {
        Config config = new Config()
                .setAccessKeyId(smsProperties.getAccessKeyId())
                .setAccessKeySecret(smsProperties.getAccessKeySecret())
                .setEndpoint(smsProperties.getEndpoint());
        return new Client(config);
    }

    /**
     * 构造模板参数 JSON：{@code {"code":"##code##","min":"5"}}，code 占位表示验证码由阿里云动态生成。
     */
    private String toTemplateParamJson() {
        return com.aliyun.teautil.Common.toJSONString(Map.of(
                "code", TEMPLATE_PARAM_CODE_PLACEHOLDER,
                TEMPLATE_PARAM_MIN_KEY, TEMPLATE_PARAM_MIN_VALUE));
    }
}
