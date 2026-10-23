package com.strayanimal.service.impl;

import com.strayanimal.common.constant.RescueReportStatus;

import com.strayanimal.common.constant.AdoptionApplyStatus;

import com.strayanimal.common.constant.AnimalStatus;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.strayanimal.dto.DashboardStatsDTO;
import com.strayanimal.entity.AdoptionApply;
import com.strayanimal.entity.Animal;
import com.strayanimal.entity.RescueReport;
import com.strayanimal.entity.User;
import com.strayanimal.mapper.AdoptionApplyMapper;
import com.strayanimal.mapper.AnimalMapper;
import com.strayanimal.mapper.RescueReportMapper;
import com.strayanimal.mapper.UserMapper;
import com.strayanimal.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据统计服务实现
 */
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    private final AnimalMapper animalMapper;
    private final AdoptionApplyMapper adoptionApplyMapper;
    private final RescueReportMapper rescueReportMapper;
    private final UserMapper userMapper;

    @Override
    public DashboardStatsDTO getDashboardStats() {
        DashboardStatsDTO dto = new DashboardStatsDTO();

        // 待领养动物
        dto.setPendingAnimals(animalMapper.selectCount(
                new LambdaQueryWrapper<Animal>().eq(Animal::getStatus, AnimalStatus.AVAILABLE)));
        // 已领养动物
        dto.setAdoptedAnimals(animalMapper.selectCount(
                new LambdaQueryWrapper<Animal>().eq(Animal::getStatus, AnimalStatus.ADOPTED)));
        // 待审核领养
        dto.setPendingAdoptions(adoptionApplyMapper.selectCount(
                new LambdaQueryWrapper<AdoptionApply>().eq(AdoptionApply::getStatus, AdoptionApplyStatus.PENDING)));
        // 待处理救助
        dto.setPendingRescues(rescueReportMapper.selectCount(
                new LambdaQueryWrapper<RescueReport>().eq(RescueReport::getStatus, RescueReportStatus.PENDING)));
        // 注册用户总数
        dto.setTotalUsers(userMapper.selectCount(null));

        // 动物总数（用于领养率计算）
        long totalAnimals = animalMapper.selectCount(null);

        // 领养率：已领养 / 动物总数 × 100
        long adopted = dto.getAdoptedAnimals();
        dto.setAdoptionRate(totalAnimals == 0 ? 0.0
                : Math.round(adopted * 1000.0 / totalAnimals) / 10.0);

        // 救助完成率：已救助 + 已结案 / 救助上报总数 × 100
        long rescued = rescueReportMapper.selectCount(
                new LambdaQueryWrapper<RescueReport>()
                        .in(RescueReport::getStatus, RescueReportStatus.RESCUED, RescueReportStatus.CLOSED));
        long totalRescues = rescueReportMapper.selectCount(null);
        dto.setRescueCompletionRate(totalRescues == 0 ? 0.0
                : Math.round(rescued * 1000.0 / totalRescues) / 10.0);

        // 近6个月动物新增趋势
        dto.setAnimalTrend(buildAnimalTrend());
        // 近6个月领养完成趋势（审核通过数量）
        dto.setAdoptionTrend(buildAdoptionTrend());
        // 近6个月用户增长趋势
        dto.setUserTrend(buildUserTrend());

        java.util.Map<String, Long> statusCounts = new java.util.LinkedHashMap<>();
        for (String st : new String[]{"待审核","审核通过","家访中","家访通过","已签署协议","已接宠","回访中","已完成","已拒绝"}) {
            statusCounts.put(st, adoptionApplyMapper.selectCount(
                    new LambdaQueryWrapper<AdoptionApply>().eq(AdoptionApply::getStatus, st)));
        }
        dto.setAdoptionStatusCounts(statusCounts);
        dto.setPendingSign(statusCounts.getOrDefault("家访通过", 0L));
        dto.setPendingPickup(statusCounts.getOrDefault("已签署协议", 0L));
        dto.setFollowUpCount(statusCounts.getOrDefault("已接宠", 0L) + statusCounts.getOrDefault("回访中", 0L));
        dto.setCompletedAdoptions(statusCounts.getOrDefault("已完成", 0L));
        long overdue = adoptionApplyMapper.selectList(new LambdaQueryWrapper<AdoptionApply>()
                        .in(AdoptionApply::getStatus, "已接宠", "回访中")
                        .isNotNull(AdoptionApply::getPickTime))
                .stream()
                .filter(a -> a.getPickTime() != null
                        && java.time.Duration.between(a.getPickTime(), java.time.LocalDateTime.now()).toDays() >= 15)
                .count();
        dto.setOverdueFollowUps(overdue);

        // 回访完成率：应跟进 = 已接宠+回访中+已完成；已完成 = 有回访记录 或 状态已完成
        List<AdoptionApply> needFu = adoptionApplyMapper.selectList(new LambdaQueryWrapper<AdoptionApply>()
                .in(AdoptionApply::getStatus, "已接宠", "回访中", "已完成"));
        long required = needFu.size();
        long done = needFu.stream().filter(a ->
                "已完成".equals(a.getStatus())
                        || (a.getFollowUpTime() != null)
                        || (a.getFollowUpNote() != null && !a.getFollowUpNote().isBlank())).count();
        dto.setFollowUpRequired(required);
        dto.setFollowUpDone(done);
        dto.setFollowUpCompletionRate(required == 0 ? 100.0
                : Math.round(done * 1000.0 / required) / 10.0);

        // 超期明细
        List<java.util.Map<String, Object>> overdueList = new ArrayList<>();
        for (AdoptionApply a : needFu) {
            if (a.getPickTime() == null) {
                continue;
            }
            long days = java.time.Duration.between(a.getPickTime(), java.time.LocalDateTime.now()).toDays();
            boolean hasFu = a.getFollowUpTime() != null || (a.getFollowUpNote() != null && !a.getFollowUpNote().isBlank());
            if (days >= 15 && !"已完成".equals(a.getStatus()) && !hasFu) {
                java.util.Map<String, Object> m = new java.util.HashMap<>();
                m.put("applyId", a.getId());
                m.put("userId", a.getUserId());
                m.put("animalId", a.getAnimalId());
                m.put("applicantName", a.getApplicantName());
                m.put("pickTime", a.getPickTime().toString());
                m.put("days", days);
                overdueList.add(m);
            }
        }
        dto.setOverdueFollowUpList(overdueList);

        java.util.Map<String, Long> archiveCounts = new java.util.LinkedHashMap<>();
        for (String r : new String[]{"良好", "一般", "异常"}) {
            archiveCounts.put(r, adoptionApplyMapper.selectCount(
                    new LambdaQueryWrapper<AdoptionApply>()
                            .eq(AdoptionApply::getStatus, "已完成")
                            .eq(AdoptionApply::getArchiveResult, r)));
        }
        // 未标注的归档
        archiveCounts.put("未标注", adoptionApplyMapper.selectCount(
                new LambdaQueryWrapper<AdoptionApply>()
                        .eq(AdoptionApply::getStatus, "已完成")
                        .isNull(AdoptionApply::getArchiveResult)));
        dto.setArchiveResultCounts(archiveCounts);
        return dto;
    }

    /**
     * 近6个月按自然月的新注册用户数量趋势
     */
    private List<Long> buildUserTrend() {
        List<Long> trend = new ArrayList<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth month = now.minusMonths(i);
            LocalDateTime start = month.atDay(1).atStartOfDay();
            LocalDateTime end = month.atEndOfMonth().atTime(23, 59, 59);
            long count = userMapper.selectCount(
                    new LambdaQueryWrapper<User>()
                            .ge(User::getCreateTime, start)
                            .le(User::getCreateTime, end));
            trend.add(count);
        }
        return trend;
    }

    /**
     * 近6个月按月的动物新增数量趋势
     */
    private List<Long> buildAnimalTrend() {
        List<Long> trend = new ArrayList<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth month = now.minusMonths(i);
            LocalDateTime start = month.atDay(1).atStartOfDay();
            LocalDateTime end = month.atEndOfMonth().atTime(23, 59, 59);
            long count = animalMapper.selectCount(
                    new LambdaQueryWrapper<Animal>()
                            .ge(Animal::getCreateTime, start)
                            .le(Animal::getCreateTime, end));
            trend.add(count);
        }
        return trend;
    }

    /**
     * 近6个月按月的领养审核通过数量趋势
     */
    private List<Long> buildAdoptionTrend() {
        List<Long> trend = new ArrayList<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            YearMonth month = now.minusMonths(i);
            LocalDateTime start = month.atDay(1).atStartOfDay();
            LocalDateTime end = month.atEndOfMonth().atTime(23, 59, 59);
            long count = adoptionApplyMapper.selectCount(
                    new LambdaQueryWrapper<AdoptionApply>()
                            .eq(AdoptionApply::getStatus, AdoptionApplyStatus.APPROVED)
                            .ge(AdoptionApply::getReviewTime, start)
                            .le(AdoptionApply::getReviewTime, end));
            trend.add(count);
        }
        return trend;
    }
}