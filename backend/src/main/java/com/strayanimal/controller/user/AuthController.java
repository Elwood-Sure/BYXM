package com.strayanimal.controller.user;

import com.strayanimal.common.constant.ErrorCode;

import com.strayanimal.common.CaptchaService;
import com.strayanimal.common.Result;
import com.strayanimal.common.VerificationCodeService;
import com.strayanimal.dto.CaptchaVO;
import com.strayanimal.dto.ForgetPasswordRequest;
import com.strayanimal.dto.LoginRequest;
import com.strayanimal.dto.RegisterRequest;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.security.JwtTokenManager;
import com.strayanimal.security.JwtUtil;
import com.strayanimal.security.SecurityUtil;
import com.strayanimal.entity.LoginLog;
import com.strayanimal.service.LoginLogService;
import com.strayanimal.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@Tag(name = "认证接口")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final JwtTokenManager jwtTokenManager;
    private final VerificationCodeService verificationCodeService;
    private final CaptchaService captchaService;
    private final LoginLogService loginLogService;
    private final com.strayanimal.common.LoginAttemptService loginAttemptService;
    private final org.springframework.data.redis.core.StringRedisTemplate redisTemplate;

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    public Result<Object> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String ip = getClientIp(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");

        // 安全加固（SEC-2）：登录前检查账号+IP 是否已被失败锁定
        if (loginAttemptService.isLocked(request.getUsername(), ip)) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "登录失败次数过多，账号已临时锁定，请10分钟后再试");
        }

        // 安全加固（SEC-2）：图形验证码强制校验，不可省略
        if (!captchaService.verifyCaptcha(request.getCaptchaKey(), request.getCaptchaCode())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "图形验证码错误");
        }

        try {
            Object data = userService.login(request);
            // 登录成功后清除失败计数与锁定标记
            loginAttemptService.clearFailures(request.getUsername(), ip);
            // 登录成功后登记 token，供注销/黑名单管理定位
            Map<?, ?> map = (Map<?, ?>) data;
            if (map != null && map.get("token") != null) {
                jwtTokenManager.register(map.get("token").toString());
            }
            // 记录登录成功日志
            try {
                Object userInfo = map != null ? map.get("userInfo") : null;
                if (userInfo instanceof com.strayanimal.entity.User) {
                    com.strayanimal.entity.User user = (com.strayanimal.entity.User) userInfo;
                    loginLogService.recordLogin(user.getId(), user.getUsername(), user.getRole(), ip, userAgent, true, null);
                }
            } catch (Exception e) {
                log.error("记录登录成功日志失败", e);
            }
            return Result.ok(data);
        } catch (Exception e) {
            // 记录一次登录失败（仅统计密码/账号校验失败，验证码错误不计入）
            int remain = loginAttemptService.recordFailure(request.getUsername(), ip);
            // 记录登录失败日志
            try {
                loginLogService.recordLogin(null, request.getUsername(), null, ip, userAgent, false, e.getMessage());
            } catch (Exception logEx) {
                log.error("记录登录失败日志失败", logEx);
            }
            if (remain <= 0) {
                throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "登录失败次数过多，账号已临时锁定，请10分钟后再试");
            }
            throw e;
        }
    }

    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        // 校验短信验证码
        if (!verificationCodeService.verify(request.getPhone(), request.getCode())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "验证码错误或已过期");
        }
        userService.register(request);
        return Result.ok();
    }

    @Operation(summary = "发送短信验证码")
    @PostMapping("/send-code")
    public Result<Void> sendCode(@RequestBody Map<String, String> body, HttpServletRequest httpRequest) {
        String phone = body.get("phone");
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "手机号格式不正确");
        }
        String ip = getClientIp(httpRequest);
        // IP 维度 60s 冷却，防轮换号码短信轰炸
        String ipKey = "sms:ip:cooldown:" + ip;
        Boolean first = redisTemplate.opsForValue().setIfAbsent(ipKey, "1", 60, java.util.concurrent.TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(first)) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "发送过于频繁，请稍后再试");
        }
        // 安全加固（SEC-1）：验证码仅通过短信通道下发，严禁在响应中返回明文
        verificationCodeService.sendVerificationCode(phone);
        return Result.ok();
    }

    @Operation(summary = "获取图形验证码")
    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha() {
        CaptchaVO captchaVO = captchaService.generateCaptcha();
        return Result.ok(captchaVO);
    }

    @Operation(summary = "忘记密码重置")
    @PostMapping("/forget-password")
    public Result<Void> forgetPassword(@Valid @RequestBody ForgetPasswordRequest request) {
        // 校验短信验证码
        if (!verificationCodeService.verify(request.getPhone(), request.getCode())) {
            throw new BusinessException("验证码错误或已过期");
        }
        // 重置密码
        userService.resetPasswordByPhone(request.getPhone(), request.getNewPassword());
        return Result.ok();
    }

    @Operation(summary = "登出（令牌失效）")
    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization,
                               HttpServletRequest httpRequest) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            jwtTokenManager.blacklist(authorization.substring(7));
        }
        // 记录登出日志
        try {
            Long userId = SecurityUtil.getCurrentUserId();
            String username = SecurityUtil.getCurrentUsername();
            String role = SecurityUtil.getCurrentRole();
            String ip = getClientIp(httpRequest);
            String userAgent = httpRequest.getHeader("User-Agent");
            if (userId != null) {
                LoginLog logoutLog = new LoginLog();
                logoutLog.setUserId(userId);
                logoutLog.setUsername(username);
                logoutLog.setRole(role);
                logoutLog.setLoginType("登出");
                logoutLog.setIpAddress(ip);
                logoutLog.setUserAgent(userAgent);
                logoutLog.setStatus("成功");
                loginLogService.save(logoutLog);
            }
        } catch (Exception e) {
            log.error("记录登出日志失败", e);
        }
        return Result.ok();
    }

    @Operation(summary = "刷新Token")
    @GetMapping("/refresh")
    public Result<String> refresh(@RequestHeader(value = "Authorization", required = false) String authorization) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录或登录已过期，请重新登录");
        }
        // 回查用户，禁用账号不可续期
        com.strayanimal.entity.User user = userService.getById(userId);
        if (user == null || !"正常".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "账号不可用，请重新登录");
        }
        String oldToken = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            oldToken = authorization.substring(7);
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        jwtTokenManager.register(token);
        // 轮换：旧 token 立即失效
        if (oldToken != null) {
            jwtTokenManager.blacklist(oldToken);
        }
        return Result.ok(token);
    }

    /**
     * 客户端 IP：仅当请求来自本机/容器网络可信代理时才解析 X-Forwarded-For，
     * 避免伪造 XFF 重置登录失败计数。
     */
    private String getClientIp(HttpServletRequest request) {
        String remote = request.getRemoteAddr();
        if (!isTrustedProxy(remote)) {
            return remote;
        }
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(xForwardedFor)) {
            int commaIndex = xForwardedFor.indexOf(',');
            if (commaIndex > 0) {
                return xForwardedFor.substring(0, commaIndex).trim();
            }
            return xForwardedFor.trim();
        }
        return remote;
    }

    private boolean isTrustedProxy(String remoteAddr) {
        if (remoteAddr == null) {
            return false;
        }
        return remoteAddr.equals("127.0.0.1")
                || remoteAddr.equals("0:0:0:0:0:0:0:1")
                || remoteAddr.startsWith("172.")
                || remoteAddr.startsWith("192.168.");
    }
}
