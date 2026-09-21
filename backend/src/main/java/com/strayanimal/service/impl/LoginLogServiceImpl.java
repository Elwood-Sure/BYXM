package com.strayanimal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.entity.LoginLog;
import com.strayanimal.mapper.LoginLogMapper;
import com.strayanimal.service.LoginLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoginLogServiceImpl extends ServiceImpl<LoginLogMapper, LoginLog> implements LoginLogService {

    @Override
    public void recordLogin(Long userId, String username, String role, String ip, String userAgent, boolean success, String failureReason) {
        try {
            LoginLog loginLog = new LoginLog();
            loginLog.setUserId(userId);
            loginLog.setUsername(username);
            loginLog.setRole(role);
            loginLog.setLoginType("登录");
            loginLog.setIpAddress(ip);
            loginLog.setUserAgent(userAgent);
            loginLog.setStatus(success ? "成功" : "失败");
            loginLog.setFailureReason(success ? null : failureReason);
            save(loginLog);
        } catch (Exception e) {
            log.error("记录登录日志失败: username={}, ip={}", username, ip, e);
        }
    }

    @Override
    public Page<LoginLog> queryPage(int page, int size, String username, String status, String loginType, LocalDateTime startTime, LocalDateTime endTime) {
        LambdaQueryWrapper<LoginLog> wrapper = new LambdaQueryWrapper<LoginLog>()
                .like(StringUtils.hasText(username), LoginLog::getUsername, username)
                .eq(StringUtils.hasText(status), LoginLog::getStatus, status)
                .eq(StringUtils.hasText(loginType), LoginLog::getLoginType, loginType)
                .ge(startTime != null, LoginLog::getCreateTime, startTime)
                .le(endTime != null, LoginLog::getCreateTime, endTime)
                .orderByDesc(LoginLog::getCreateTime);
        return page(new Page<>(page, size), wrapper);
    }
}
