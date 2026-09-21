package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.entity.OperationLog;

public interface OperationLogService extends IService<OperationLog> {

    /**
     * 查询操作日志分页列表
     */
    Page<OperationLog> queryPage(int page, int size, String username, String action);
}