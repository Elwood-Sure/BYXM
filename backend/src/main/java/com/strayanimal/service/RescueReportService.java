package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.entity.RescueReport;

import java.math.BigDecimal;
import java.util.List;

public interface RescueReportService extends IService<RescueReport> {

    /**
     * 救助上报
     */
    void report(String location, String description, String images, Integer animalCount, BigDecimal lng, BigDecimal lat);

    /**
     * 查询我的救助记录
     */
    Page<RescueReport> queryMyPage(int page, int size);

    /**
     * 获取我的救助详情（用户端，校验归属权）
     */
    RescueReport getMyDetail(Long id);

    /**
     * 查询救助列表（管理端，支持分页+状态筛选）
     */
    Page<RescueReport> queryPage(int page, int size, String status);

    /**
     * 管理员接单处理
     */
    void handle(Long id);

    /**
     * 解决/结案
     */
    void resolve(Long id, String status, String followNotes);

    /**
     * 批量结案救助
     */
    void batchResolve(List<Long> ids, String status, String followNotes);
}
