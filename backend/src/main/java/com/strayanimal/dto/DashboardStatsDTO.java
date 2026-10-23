package com.strayanimal.dto;

import lombok.Data;

import java.util.List;

/**
 * 数据看板统计响应
 * 对应前端 /api/admin/dashboard/stats 调用的数据结构
 */
@Data
public class DashboardStatsDTO {

    /** 待领养动物数量 */
    private long pendingAnimals;

    /** 待审核领养数量 */
    private long pendingAdoptions;

    /** 待处理救助数量 */
    private long pendingRescues;

    /** 注册用户总数 */
    private long totalUsers;

    /** 已领养动物数量（领养率饼图） */
    private long adoptedAnimals;

    /** 动物数量趋势（近6个月新增，按月顺序） */
    private List<Long> animalTrend;

    /** 领养完成趋势（近6个月审核通过，按月顺序） */
    private List<Long> adoptionTrend;

    /** 领养率（已领养动物数 / 动物总数 × 100，保留 1 位小数） */
    private double adoptionRate;

    /** 救助完成率（已救助+已结案 / 救助上报总数 × 100，保留 1 位小数） */
    private double rescueCompletionRate;

    /** 用户增长趋势（近6个月新注册用户数，按自然月递增顺序） */
    private List<Long> userTrend;

    /** 领养状态分布（status -> 数量） */
    private java.util.Map<String, Long> adoptionStatusCounts;

    /** 待签约数量（家访通过） */
    private long pendingSign;

    /** 待接宠数量（已签署协议） */
    private long pendingPickup;

    /** 回访中数量 */
    private long followUpCount;

    /** 已归档/完成数量 */
    private long completedAdoptions;

    /** 逾期未回访数量 */
    private long overdueFollowUps;

    /** 回访完成率（已回访/应跟进 × 100，1 位小数） */
    private double followUpCompletionRate;

    /** 应跟进（已接宠+回访中+已完成） */
    private long followUpRequired;

    /** 已产生回访记录的申请数 */
    private long followUpDone;

    /** 超期未回访明细 */
    private List<java.util.Map<String, Object>> overdueFollowUpList;

    /** 归档结论分布 */
    private java.util.Map<String, Long> archiveResultCounts;
}