package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.entity.LoginLog;

import java.time.LocalDateTime;

public interface LoginLogService extends IService<LoginLog> {

    /**
     * 记录登录日志
     */
    void recordLogin(Long userId, String username, String role, String ip, String userAgent, boolean success, String failureReason);

    /**
     * 分页查询登录日志
     */
    Page<LoginLog> queryPage(int page, int size, String username, String status, String loginType, LocalDateTime startTime, LocalDateTime endTime);
}
