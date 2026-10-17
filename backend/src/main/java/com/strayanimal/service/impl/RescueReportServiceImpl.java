package com.strayanimal.service.impl;

import com.strayanimal.common.constant.ErrorCode;

import com.strayanimal.common.constant.RescueReportStatus;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.entity.RescueReport;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.mapper.RescueReportMapper;
import com.strayanimal.security.SecurityUtil;
import com.strayanimal.service.MessageService;
import com.strayanimal.service.RescueReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RescueReportServiceImpl extends ServiceImpl<RescueReportMapper, RescueReport> implements RescueReportService {

    private final MessageService messageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void report(String location, String description, String images, Integer animalCount, BigDecimal lng, BigDecimal lat) {
        RescueReport report = new RescueReport();
        report.setUserId(SecurityUtil.getCurrentUserId());
        report.setLocation(location);
        report.setDescription(description);
        report.setImages(images);
        report.setAnimalCount(animalCount != null ? animalCount : 1);
        report.setStatus(RescueReportStatus.PENDING);
        report.setLng(lng);
        report.setLat(lat);

        save(report);
        log.info("用户 {} 救助上报: reportId={}", SecurityUtil.getCurrentUserId(), report.getId());
    }

    @Override
    public Page<RescueReport> queryMyPage(int page, int size) {
        LambdaQueryWrapper<RescueReport> wrapper = new LambdaQueryWrapper<RescueReport>()
                .eq(RescueReport::getUserId, SecurityUtil.getCurrentUserId())
                .orderByDesc(RescueReport::getCreateTime);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    public RescueReport getMyDetail(Long id) {
        RescueReport report = getById(id);
        if (report == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "救助记录不存在");
        }
        Long userId = SecurityUtil.getCurrentUserId();
        if (!report.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看他人的救助记录");
        }
        return report;
    }

    @Override
    public Page<RescueReport> queryPage(int page, int size, String status) {
        LambdaQueryWrapper<RescueReport> wrapper = new LambdaQueryWrapper<RescueReport>()
                .eq(status != null && !status.isEmpty(), RescueReport::getStatus, status)
                .orderByDesc(RescueReport::getCreateTime);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id) {
        RescueReport report = getById(id);
        if (report == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "救助记录不存在");
        }
        if (!RescueReportStatus.PENDING.equals(report.getStatus())) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该救助记录当前状态无法接单处理");
        }
        boolean updated = update(new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<RescueReport>()
                .eq(RescueReport::getId, id)
                .eq(RescueReport::getStatus, RescueReportStatus.PENDING)
                .set(RescueReport::getStatus, RescueReportStatus.PROCESSING)
                .set(RescueReport::getHandlerId, SecurityUtil.getCurrentUserId()));
        if (!updated) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该救助已被接单或状态不允许");
        }
        report.setStatus(RescueReportStatus.PROCESSING);
        report.setHandlerId(SecurityUtil.getCurrentUserId());

        // 发送接单通知
        try {
            messageService.sendMessage(report.getUserId(), "救助已接单",
                    "您上报的救助已被管理员接单处理，请关注后续进展。",
                    "RESCUE", report.getId(), "RESCUE_REPORT");
        } catch (Exception e) {
            log.warn("发送救助接单消息失败: reportId={}, userId={}", id, report.getUserId(), e);
        }

        log.info("管理员 {} 接单处理救助: reportId={}", SecurityUtil.getCurrentUserId(), id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resolve(Long id, String status, String followNotes) {
        RescueReport report = getById(id);
        if (report == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "救助记录不存在");
        }
        // 终端状态（已结案/无法处理）不可再变更
        String current = report.getStatus();
        if (RescueReportStatus.CLOSED.equals(current) || RescueReportStatus.UNRESOLVED.equals(current)) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该救助记录已处于终态，无法再次操作");
        }
        // 校验目标状态合法性
        boolean validTarget = RescueReportStatus.RESCUED.equals(status) || RescueReportStatus.CLOSED.equals(status) || RescueReportStatus.UNRESOLVED.equals(status);
        if (!validTarget) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的救助处理状态，仅支持：已救助/已结案/无法处理");
        }
        // 无法处理必须填写跟进说明
        if (RescueReportStatus.UNRESOLVED.equals(status) && (followNotes == null || followNotes.isBlank())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "标记无法处理必须填写原因说明");
        }
        // 已结案/无法处理为终态，记录解决时间
        boolean terminal = RescueReportStatus.CLOSED.equals(status) || RescueReportStatus.UNRESOLVED.equals(status);
        com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<RescueReport> uw =
                new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<RescueReport>()
                        .eq(RescueReport::getId, id)
                        // 非终态才能流转，防并发重复结案
                        .notIn(RescueReport::getStatus, RescueReportStatus.CLOSED, RescueReportStatus.UNRESOLVED)
                        .set(RescueReport::getStatus, status)
                        .set(RescueReport::getFollowNotes, followNotes);
        if (terminal) {
            uw.set(RescueReport::getResolveTime, LocalDateTime.now());
        }
        boolean updated = update(uw);
        if (!updated) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该救助记录状态已变更，请刷新后重试");
        }
        report.setStatus(status);
        report.setFollowNotes(followNotes);

        // 发送结案通知
        try {
            String msgTitle = "救助处理结果";
            String msgContent;
            if (RescueReportStatus.RESCUED.equals(status)) {
                msgContent = "您上报的救助已完成救助处理。";
            } else if (RescueReportStatus.CLOSED.equals(status)) {
                msgContent = "您上报的救助已结案。";
            } else {
                msgContent = "您上报的救助无法处理，原因：" + (followNotes != null ? followNotes : "未填写");
            }
            messageService.sendMessage(report.getUserId(), msgTitle, msgContent,
                    "RESCUE", report.getId(), "RESCUE_REPORT");
        } catch (Exception e) {
            log.warn("发送救助结案消息失败: reportId={}, userId={}", id, report.getUserId(), e);
        }

        log.info("管理员 {} 解决救助: reportId={}, status={}", SecurityUtil.getCurrentUserId(), id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchResolve(List<Long> ids, String status, String followNotes) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        // 校验目标状态合法性
        boolean validTarget = RescueReportStatus.RESCUED.equals(status) || RescueReportStatus.CLOSED.equals(status) || RescueReportStatus.UNRESOLVED.equals(status);
        if (!validTarget) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的救助处理状态，仅支持：已救助/已结案/无法处理");
        }
        // 无法处理必须填写跟进说明
        if (RescueReportStatus.UNRESOLVED.equals(status) && (followNotes == null || followNotes.isBlank())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "标记无法处理必须填写原因说明");
        }
        Long handlerId = SecurityUtil.getCurrentUserId();
        int successCount = 0;
        for (Long id : ids) {
            RescueReport report = getById(id);
            if (report == null) {
                log.warn("批量结案跳过不存在的救助记录: reportId={}", id);
                continue;
            }
            // 只有处理中的才能结案（条件更新，防并发）
            boolean terminal = RescueReportStatus.CLOSED.equals(status) || RescueReportStatus.UNRESOLVED.equals(status);
            com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<RescueReport> uw =
                    new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<RescueReport>()
                            .eq(RescueReport::getId, id)
                            .eq(RescueReport::getStatus, RescueReportStatus.PROCESSING)
                            .set(RescueReport::getStatus, status)
                            .set(RescueReport::getFollowNotes, followNotes);
            if (terminal) {
                uw.set(RescueReport::getResolveTime, LocalDateTime.now());
            }
            if (!update(uw)) {
                log.warn("批量结案跳过非处理中状态的救助记录: reportId={}", id);
                continue;
            }

            // 发送结案通知
            try {
                String msgTitle = "救助处理结果";
                String msgContent;
                if (RescueReportStatus.RESCUED.equals(status)) {
                    msgContent = "您上报的救助已完成救助处理。";
                } else if (RescueReportStatus.CLOSED.equals(status)) {
                    msgContent = "您上报的救助已结案。";
                } else {
                    msgContent = "您上报的救助无法处理，原因：" + (followNotes != null ? followNotes : "未填写");
                }
                messageService.sendMessage(report.getUserId(), msgTitle, msgContent,
                        "RESCUE", report.getId(), "RESCUE_REPORT");
            } catch (Exception e) {
                log.warn("批量结案发送消息失败: reportId={}, userId={}", id, report.getUserId(), e);
            }

            successCount++;
        }
        log.info("管理员 {} 批量结案救助: ids={}, status={}, 成功数量={}", handlerId, ids, status, successCount);
    }
}
