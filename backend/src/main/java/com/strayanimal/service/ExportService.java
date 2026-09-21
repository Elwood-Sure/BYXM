package com.strayanimal.service;

import com.strayanimal.dto.AnimalPageQuery;
import com.strayanimal.dto.NewsPageQuery;
import jakarta.servlet.http.HttpServletResponse;

public interface ExportService {

    /**
     * 导出动物数据
     */
    void exportAnimals(HttpServletResponse response, AnimalPageQuery query);

    /**
     * 导出用户数据
     */
    void exportUsers(HttpServletResponse response, String keyword);

    /**
     * 导出领养申请数据
     */
    void exportAdoptions(HttpServletResponse response, String status);

    /**
     * 导出救助上报数据
     */
    void exportRescues(HttpServletResponse response, String status);

    /**
     * 导出资讯数据
     */
    void exportNews(HttpServletResponse response, NewsPageQuery query);

    /**
     * 导出操作日志
     */
    void exportOperationLogs(HttpServletResponse response, String username, String action);

    /**
     * 导出登录日志
     */
    void exportLoginLogs(HttpServletResponse response, String username, String status);
}
