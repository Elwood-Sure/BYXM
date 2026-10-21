package com.strayanimal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.common.constant.ErrorCode;
import com.strayanimal.entity.VolunteerApply;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.mapper.VolunteerApplyMapper;
import com.strayanimal.security.SecurityUtil;
import com.strayanimal.service.MessageService;
import com.strayanimal.service.VolunteerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class VolunteerServiceImpl extends ServiceImpl<VolunteerApplyMapper, VolunteerApply>
        implements VolunteerService {

    private final MessageService messageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void apply(VolunteerApply apply) {
        apply.setUserId(SecurityUtil.getCurrentUserId());
        apply.setStatus("待审核");
        save(apply);
        log.info("志愿者报名: id={}, type={}", apply.getId(), apply.getType());
    }

    @Override
    public Page<VolunteerApply> queryMyPage(int page, int size) {
        return page(new Page<>(page, size), new LambdaQueryWrapper<VolunteerApply>()
                .eq(VolunteerApply::getUserId, SecurityUtil.getCurrentUserId())
                .orderByDesc(VolunteerApply::getCreateTime));
    }

    @Override
    public Page<VolunteerApply> queryAdminPage(int page, int size, String status) {
        return page(new Page<>(page, size), new LambdaQueryWrapper<VolunteerApply>()
                .eq(status != null && !status.isEmpty(), VolunteerApply::getStatus, status)
                .orderByDesc(VolunteerApply::getCreateTime));
    }

    @Override
    public String getMyStatus() {
        VolunteerApply one = getOne(new LambdaQueryWrapper<VolunteerApply>()
                .eq(VolunteerApply::getUserId, SecurityUtil.getCurrentUserId())
                .orderByDesc(VolunteerApply::getCreateTime)
                .last("LIMIT 1"));
        return one == null ? null : one.getStatus();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, String status, String comment) {
        if (!"已通过".equals(status) && !"已拒绝".equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效状态，仅支持：已通过/已拒绝");
        }
        VolunteerApply apply = getById(id);
        if (apply == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "报名不存在");
        }
        boolean ok = update(new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<VolunteerApply>()
                .eq(VolunteerApply::getId, id)
                .eq(VolunteerApply::getStatus, "待审核")
                .set(VolunteerApply::getStatus, status)
                .set(VolunteerApply::getReviewComment, comment)
                .set(VolunteerApply::getReviewerId, SecurityUtil.getCurrentUserId())
                .set(VolunteerApply::getReviewTime, LocalDateTime.now()));
        if (!ok) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该报名已处理");
        }
        try {
            String title = "志愿者报名审核结果";
            String content = "您的志愿者报名审核结果：" + status
                    + (comment != null && !comment.isBlank() ? "。备注：" + comment : "");
            messageService.sendMessage(apply.getUserId(), title, content, "SYSTEM", id, "VOLUNTEER");
        } catch (Exception e) {
            log.warn("发送志愿者审核消息失败: id={}", id, e);
        }
    }
}
