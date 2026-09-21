package com.strayanimal.service;

import com.strayanimal.dto.DashboardStatsDTO;

/**
 * 数据统计服务
 */
public interface StatisticsService {

    /**
     * 获取管理端数据看板统计
     */
    DashboardStatsDTO getDashboardStats();
}