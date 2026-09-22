package com.strayanimal.service;

import com.strayanimal.dto.AnimalPageQuery;
import com.strayanimal.dto.NewsPageQuery;
import jakarta.servlet.http.HttpServletResponse;

import java.time.LocalDateTime;

public interface ExportService {

    /**
     * 导出动物数据
     *
     * @param startTime 创建时间范围起始（可选，含）
     * @param endTime   创建时间范围结束（可选，含）
     */
    void exportAnimals(HttpServletResponse response, AnimalPageQuery query,
                       LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 导出用户数据
     *
     * @param startTime 创建时间范围起始（可选，含）
     * @param endTime   创建时间范围结束（可选，含）
     */
    void exportUsers(HttpServletResponse response, String keyword,
                     LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 导出领养申请数据
     *
     * @param startTime 创建时间范围起始（可选，含）
     * @param endTime   创建时间范围结束（可选，含）
     */
    void exportAdoptions(HttpServletResponse response, String status,
                         LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 导出救助上报数据
     *
     * @param startTime 创建时间范围起始（可选，含）
     * @param endTime   创建时间范围结束（可选，含）
     */
    void exportRescues(HttpServletResponse response, String status,
                       LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 导出资讯数据
     *
     * @param startTime 创建时间范围起始（可选，含）
     * @param endTime   创建时间范围结束（可选，含）
     */
    void exportNews(HttpServletResponse response, NewsPageQuery query,
                    LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 导出操作日志
     *
     * @param startTime 创建时间范围起始（可选，含）
     * @param endTime   创建时间范围结束（可选，含）
     */
    void exportOperationLogs(HttpServletResponse response, String username, String action,
                             LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 导出登录日志
     *
     * @param startTime 创建时间范围起始（可选，含）
     * @param endTime   创建时间范围结束（可选，含）
     */
    void exportLoginLogs(HttpServletResponse response, String username, String status,
                         LocalDateTime startTime, LocalDateTime endTime);
}
