package com.strayanimal.service.impl;

import com.strayanimal.common.constant.ErrorCode;

import com.strayanimal.common.constant.AdoptionApplyStatus;

import com.strayanimal.common.constant.AnimalStatus;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.strayanimal.dto.AdoptionApplyDTO;
import com.strayanimal.entity.AdoptionApply;
import com.strayanimal.entity.Animal;
import com.strayanimal.exception.BusinessException;
import com.strayanimal.entity.AdoptionFollowUp;
import com.strayanimal.mapper.AdoptionApplyMapper;
import com.strayanimal.mapper.AdoptionFollowUpMapper;
import com.strayanimal.security.SecurityUtil;
import com.strayanimal.service.AdoptionApplyService;
import com.strayanimal.service.AnimalService;
import com.strayanimal.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdoptionApplyServiceImpl extends ServiceImpl<AdoptionApplyMapper, AdoptionApply> implements AdoptionApplyService {

    private final AnimalService animalService;
    private final MessageService messageService;
    private final AdoptionFollowUpMapper adoptionFollowUpMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void apply(AdoptionApplyDTO dto) {
        // 对动物行加锁后再查重：同一动物的并发申请会在此串行化，避免“先查后插”产生重复待审核申请
        Animal animal = animalService.getByIdForUpdate(dto.getAnimalId());
        if (animal == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "动物不存在");
        }
        if (!AnimalStatus.AVAILABLE.equals(animal.getStatus())) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该动物已被领养，无法重复申请");
        }

        // 重复申请拦截：同一用户对同一动物存在「待审核」申请时拒绝新申请
        Long userId = SecurityUtil.getCurrentUserId();
        Long pendingCount = count(new LambdaQueryWrapper<AdoptionApply>()
                .eq(AdoptionApply::getAnimalId, dto.getAnimalId())
                .eq(AdoptionApply::getUserId, userId)
                .eq(AdoptionApply::getStatus, AdoptionApplyStatus.PENDING));
        if (pendingCount > 0) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "您对该动物已提交过申请，请等待审核结果");
        }

        AdoptionApply apply = new AdoptionApply();
        apply.setAnimalId(dto.getAnimalId());
        apply.setUserId(userId);
        apply.setApplicantName(dto.getApplicantName());
        apply.setPhone(dto.getPhone());
        apply.setEmail(dto.getEmail());
        apply.setAddress(dto.getAddress());
        apply.setHousingType(dto.getHousingType());
        apply.setHasExperience(dto.getHasExperience());
        apply.setReason(dto.getReason());
        apply.setStatus(AdoptionApplyStatus.PENDING);

        save(apply);
        log.info("用户 {} 提交领养申请: animalId={}, applyId={}", userId, dto.getAnimalId(), apply.getId());
    }

    @Override
    public Page<AdoptionApply> queryMyPage(int page, int size) {
        LambdaQueryWrapper<AdoptionApply> wrapper = new LambdaQueryWrapper<AdoptionApply>()
                .eq(AdoptionApply::getUserId, SecurityUtil.getCurrentUserId())
                .orderByDesc(AdoptionApply::getCreateTime);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    public AdoptionApply getMyDetail(Long id) {
        AdoptionApply apply = getById(id);
        if (apply == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "领养申请不存在");
        }
        Long userId = SecurityUtil.getCurrentUserId();
        if (!apply.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看他人的领养申请");
        }
        return apply;
    }

    @Override
    public Page<AdoptionApply> queryReviewPage(int page, int size, String status) {
        LambdaQueryWrapper<AdoptionApply> wrapper = new LambdaQueryWrapper<AdoptionApply>()
                .eq(status != null && !status.isEmpty(), AdoptionApply::getStatus, status)
                .orderByDesc(AdoptionApply::getCreateTime);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    public Page<AdoptionApply> queryReviewPage(int page, int size, String status, String archiveResult) {
        LambdaQueryWrapper<AdoptionApply> wrapper = new LambdaQueryWrapper<AdoptionApply>()
                .eq(status != null && !status.isBlank(), AdoptionApply::getStatus, status)
                .eq(archiveResult != null && !archiveResult.isBlank(), AdoptionApply::getArchiveResult, archiveResult)
                .orderByDesc(AdoptionApply::getCreateTime);
        return page(new Page<>(page, size), wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, String status, String comment) {
        AdoptionApply apply = getById(id);
        if (apply == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "领养申请不存在");
        }
        if (!AdoptionApplyStatus.PENDING.equals(apply.getStatus())) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该申请已被审核，无法重复操作");
        }
        if (AdoptionApplyStatus.REJECTED.equals(status) && (comment == null || comment.isBlank())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "拒绝申请必须填写拒绝原因");
        }
        if (!AdoptionApplyStatus.APPROVED.equals(status) && !AdoptionApplyStatus.REJECTED.equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的审核状态，仅支持：审核通过/已拒绝");
        }

        apply.setStatus(status);
        apply.setReviewComment(comment);
        apply.setReviewerId(SecurityUtil.getCurrentUserId());
        apply.setReviewTime(LocalDateTime.now());

        // 审核通过前校验动物当前状态：仅「待领养」可流转，并发下防止多份申请重复置为已领养
        if (AdoptionApplyStatus.APPROVED.equals(status)) {
            boolean adopted = animalService.markAdoptedIfPending(apply.getAnimalId());
            if (!adopted) {
                throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该动物当前状态不可领养，可能已被其他申请领养，请刷新后重试");
            }
        }
        // 审核拒绝：动物退回待领养，允许重新申请
        if (AdoptionApplyStatus.REJECTED.equals(status)) {
            animalService.markAvailableIfAdopted(apply.getAnimalId());
        }

        boolean updated = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .eq(AdoptionApply::getStatus, AdoptionApplyStatus.PENDING)
                .set(AdoptionApply::getStatus, status)
                .set(AdoptionApply::getReviewComment, comment)
                .set(AdoptionApply::getReviewerId, SecurityUtil.getCurrentUserId())
                .set(AdoptionApply::getReviewTime, LocalDateTime.now()));
        if (!updated) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该申请已被处理，请刷新后重试");
        }

        // 发送审核结果通知
        try {
            String msgTitle = "领养申请审核结果";
            String msgContent = AdoptionApplyStatus.APPROVED.equals(status)
                    ? "您的领养申请已审核通过，请等待后续联系。"
                    : "您的领养申请未通过审核，原因：" + (comment != null ? comment : "未填写");
            messageService.sendMessage(apply.getUserId(), msgTitle, msgContent, "ADOPTION", apply.getId(), "ADOPTION_APPLY");
        } catch (Exception e) {
            log.warn("发送领养审核消息失败: applyId={}, userId={}", id, apply.getUserId(), e);
        }

        log.info("管理员 {} 审核领养申请: applyId={}, status={}", SecurityUtil.getCurrentUserId(), id, status);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void signAgreement(Long id) {
        AdoptionApply apply = getById(id);
        if (apply == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "领养申请不存在");
        }
        if (!AdoptionApplyStatus.APPROVED.equals(apply.getStatus())) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "只有审核通过的申请才能签署协议");
        }
        boolean updated = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .eq(AdoptionApply::getStatus, AdoptionApplyStatus.APPROVED)
                .set(AdoptionApply::getStatus, AdoptionApplyStatus.AGREED));
        if (!updated) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该申请状态已变更，请刷新后重试");
        }
        log.info("管理员 {} 签署领养协议: applyId={}", SecurityUtil.getCurrentUserId(), id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelApply(Long id) {
        Long userId = SecurityUtil.getCurrentUserId();
        AdoptionApply apply = getById(id);
        if (apply == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "领养申请不存在");
        }
        if (!apply.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权撤回他人的领养申请");
        }
        if (!AdoptionApplyStatus.PENDING.equals(apply.getStatus())) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "只有待审核的申请才能撤回");
        }
        boolean updated = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .eq(AdoptionApply::getStatus, AdoptionApplyStatus.PENDING)
                .set(AdoptionApply::getStatus, AdoptionApplyStatus.CANCELLED));
        if (!updated) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "该申请已被处理，无法撤回");
        }
        log.info("用户 {} 撤回收养申请: applyId={}", userId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchReview(List<Long> ids, String status, String comment) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        if (!AdoptionApplyStatus.APPROVED.equals(status) && !AdoptionApplyStatus.REJECTED.equals(status)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的审核状态，仅支持：审核通过/已拒绝");
        }
        if (AdoptionApplyStatus.REJECTED.equals(status) && (comment == null || comment.isBlank())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "拒绝申请必须填写拒绝原因");
        }
        Long reviewerId = SecurityUtil.getCurrentUserId();
        int successCount = 0;
        int failedCount = 0;
        for (Long id : ids) {
            AdoptionApply apply = getById(id);
            if (apply == null) {
                log.warn("批量审核跳过不存在的申请: applyId={}", id);
                failedCount++;
                continue;
            }
            if (!AdoptionApplyStatus.PENDING.equals(apply.getStatus())) {
                log.warn("批量审核跳过非待审核的申请: applyId={}, currentStatus={}", id, apply.getStatus());
                failedCount++;
                continue;
            }
            // 审核通过前校验动物当前状态：仅「待领养」可流转，并发防护
            if (AdoptionApplyStatus.APPROVED.equals(status)) {
                boolean adopted = animalService.markAdoptedIfPending(apply.getAnimalId());
                if (!adopted) {
                    log.warn("批量审核跳过：动物状态非待领养，可能已被其他申请领养, applyId={}, animalId={}", id, apply.getAnimalId());
                    failedCount++;
                    continue;
                }
            }
            boolean updated = update(new LambdaUpdateWrapper<AdoptionApply>()
                    .eq(AdoptionApply::getId, id)
                    .eq(AdoptionApply::getStatus, AdoptionApplyStatus.PENDING)
                    .set(AdoptionApply::getStatus, status)
                    .set(AdoptionApply::getReviewComment, comment)
                    .set(AdoptionApply::getReviewerId, reviewerId)
                    .set(AdoptionApply::getReviewTime, LocalDateTime.now()));
            if (!updated) {
                log.warn("批量审核跳过（状态已变更）: applyId={}", id);
                failedCount++;
                continue;
            }

            // 发送审核结果通知
            try {
                String msgTitle = "领养申请审核结果";
                String msgContent = AdoptionApplyStatus.APPROVED.equals(status)
                        ? "您的领养申请已审核通过，请等待后续联系。"
                        : "您的领养申请未通过审核，原因：" + (comment != null ? comment : "未填写");
                messageService.sendMessage(apply.getUserId(), msgTitle, msgContent, "ADOPTION", apply.getId(), "ADOPTION_APPLY");
            } catch (Exception e) {
                log.warn("批量审核发送消息失败: applyId={}, userId={}", id, apply.getUserId(), e);
            }

            successCount++;
        }
        log.info("管理员 {} 批量审核领养申请: ids={}, status={}, 成功数量={}, 失败/跳过数量={}", reviewerId, ids, status, successCount, failedCount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void scheduleVisit(Long id, String visitTime, String visitNote, Long assigneeId) {
        boolean ok = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .in(AdoptionApply::getStatus, AdoptionApplyStatus.APPROVED, AdoptionApplyStatus.VISITING)
                .set(AdoptionApply::getStatus, AdoptionApplyStatus.VISITING)
                .set(AdoptionApply::getVisitTime, visitTime != null ? LocalDateTime.parse(visitTime.replace(' ', 'T')) : LocalDateTime.now())
                .set(AdoptionApply::getVisitStatus, "已安排")
                .set(AdoptionApply::getVisitAssigneeId, assigneeId)
                .set(AdoptionApply::getVisitNote, visitNote));
        if (!ok) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "当前状态无法安排家访");
        }
        try {
            AdoptionApply apply = getById(id);
            if (apply != null && assigneeId != null) {
                messageService.sendMessage(assigneeId, "家访任务提醒",
                        "家访任务（申请#" + id + "，时间 " + visitTime + "）与您相关，请关注工作台。", "VOLUNTEER", id, "HOME_VISIT");
            }
            if (apply != null) {
                messageService.sendMessage(apply.getUserId(), "家访任务已发布",
                        "您的领养申请已发布家访任务，时间 " + visitTime + "，工作人员将报名参与。", "ADOPTION", id, "ADOPTION_APPLY");
            }
        } catch (Exception e) {
            log.warn("发送家访安排消息失败: id={}", id, e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void visitResult(Long id, boolean passed, String note) {
        String next = passed ? AdoptionApplyStatus.VISIT_PASSED : AdoptionApplyStatus.REJECTED;
        boolean ok = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .eq(AdoptionApply::getStatus, AdoptionApplyStatus.VISITING)
                .set(AdoptionApply::getStatus, next)
                .set(AdoptionApply::getVisitStatus, passed ? "通过" : "不通过")
                .set(AdoptionApply::getVisitNote, note));
        if (!ok) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "当前状态无法录入家访结果");
        }
        if (!passed) {
            AdoptionApply apply = getById(id);
            if (apply != null) {
                animalService.markAvailableIfAdopted(apply.getAnimalId());
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void userSignAgreement(Long id) {
        AdoptionApply apply = getById(id);
        if (apply == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "领养申请不存在");
        }
        Long userId = SecurityUtil.getCurrentUserId();
        if (!apply.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权签署他人申请");
        }
        boolean ok = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .eq(AdoptionApply::getStatus, AdoptionApplyStatus.VISIT_PASSED)
                .set(AdoptionApply::getStatus, AdoptionApplyStatus.AGREED)
                .set(AdoptionApply::getAgreementSigned, 1)
                .set(AdoptionApply::getSignTime, LocalDateTime.now()));
        if (!ok) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "当前状态无法签署协议（需家访通过）");
        }
        try {
            messageService.sendMessage(apply.getUserId(), "领养协议已签署",
                    "请按约定时间与救助站联系接宠。", "ADOPTION", id, "ADOPTION_APPLY");
        } catch (Exception e) {
            log.warn("发送签署消息失败: id={}", id, e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markPickedUp(Long id) {
        boolean ok = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .eq(AdoptionApply::getStatus, AdoptionApplyStatus.AGREED)
                .set(AdoptionApply::getStatus, AdoptionApplyStatus.PICKED_UP)
                .set(AdoptionApply::getPickTime, LocalDateTime.now()));
        if (!ok) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "当前状态无法确认接宠");
        }
        try {
            messageService.sendMessage(getById(id).getUserId(), "已确认接宠",
                    "领养流程进入回访阶段，欢迎分享宠物近照。", "ADOPTION", id, "ADOPTION_APPLY");
        } catch (Exception e) {
            log.warn("发送接宠消息失败: id={}", id, e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitFollowUp(Long id, String note, String images, String followType, String result) {
        AdoptionApply apply = getById(id);
        if (apply == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "领养申请不存在");
        }
        if (!apply.getUserId().equals(SecurityUtil.getCurrentUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作他人申请");
        }
        if (note == null || note.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请填写回访内容");
        }
        boolean ok = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .in(AdoptionApply::getStatus, AdoptionApplyStatus.PICKED_UP, AdoptionApplyStatus.FOLLOW_UP)
                .set(AdoptionApply::getStatus, AdoptionApplyStatus.FOLLOW_UP)
                .set(AdoptionApply::getFollowUpNote, note)
                .set(AdoptionApply::getFollowUpImages, images)
                .set(AdoptionApply::getFollowUpTime, LocalDateTime.now()));
        if (!ok) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "当前状态无法提交回访");
        }
        // 追加一条回访记录（支持多次）
        AdoptionFollowUp rec = new AdoptionFollowUp();
        rec.setApplyId(id);
        rec.setUserId(apply.getUserId());
        rec.setNote(note);
        rec.setImages(images);
        rec.setFollowType(followType != null && !followType.isBlank() ? followType : "线上回访");
        rec.setResult(result != null && !result.isBlank() ? result : "良好");
        adoptionFollowUpMapper.insert(rec);
        try {
            messageService.sendMessage(1L, "收到领养回访反馈",
                    "领养申请#" + id + " 提交了回访记录。", "ADOPTION", id, "ADOPTION_APPLY");
        } catch (Exception e) {
            log.warn("回访通知失败: id={}", id, e);
        }
    }

    @Override
    public java.util.List<AdoptionFollowUp> listFollowUps(Long id) {
        AdoptionApply apply = getById(id);
        if (apply == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "领养申请不存在");
        }
        Long userId = SecurityUtil.getCurrentUserId();
        String role = SecurityUtil.getCurrentRole();
        boolean isAdmin = "ADMIN".equals(role) || "SUPER_ADMIN".equals(role);
        if (!isAdmin && !apply.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权查看他人的回访记录");
        }
        return adoptionFollowUpMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AdoptionFollowUp>()
                        .eq(AdoptionFollowUp::getApplyId, id)
                        .orderByAsc(AdoptionFollowUp::getCreateTime));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archiveAdoption(Long id, String note, String archiveResult) {
        boolean ok = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .in(AdoptionApply::getStatus, AdoptionApplyStatus.PICKED_UP, AdoptionApplyStatus.FOLLOW_UP)
                .set(AdoptionApply::getStatus, AdoptionApplyStatus.COMPLETED)
                .set(AdoptionApply::getReviewComment, note != null && !note.isBlank() ? note : "已归档")
                .set(AdoptionApply::getArchiveResult, archiveResult != null && !archiveResult.isBlank() ? archiveResult : "良好"))
                ;
        if (!ok) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "当前状态无法归档结案");
        }
        try {
            AdoptionApply apply = getById(id);
            if (apply != null) {
                messageService.sendMessage(apply.getUserId(), "领养已完成并归档",
                        "您的领养流程已归档结案，感谢配合回访。", "ADOPTION", id, "ADOPTION_APPLY");
            }
        } catch (Exception e) {
            log.warn("归档消息失败: id={}", id, e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeAdoption(Long id, String note, String archiveResult) {
        boolean ok = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .in(AdoptionApply::getStatus, AdoptionApplyStatus.PICKED_UP, AdoptionApplyStatus.FOLLOW_UP)
                .set(AdoptionApply::getStatus, AdoptionApplyStatus.COMPLETED)
                .set(AdoptionApply::getReviewComment, note)
                .set(AdoptionApply::getArchiveResult, archiveResult != null && !archiveResult.isBlank() ? archiveResult : "良好"));
        if (!ok) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "当前状态无法完成领养");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateArchive(Long id, String note, String archiveResult) {
        boolean ok = update(new LambdaUpdateWrapper<AdoptionApply>()
                .eq(AdoptionApply::getId, id)
                .eq(AdoptionApply::getStatus, AdoptionApplyStatus.COMPLETED)
                .set(note != null, AdoptionApply::getReviewComment, note)
                .set(archiveResult != null && !archiveResult.isBlank(), AdoptionApply::getArchiveResult, archiveResult));
        if (!ok) {
            throw new BusinessException(ErrorCode.BIZ_CONFLICT, "仅已归档记录可编辑");
        }
    }
}
