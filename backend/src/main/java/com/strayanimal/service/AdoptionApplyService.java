package com.strayanimal.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.strayanimal.dto.AdoptionApplyDTO;
import com.strayanimal.entity.AdoptionApply;

import java.util.List;

public interface AdoptionApplyService extends IService<AdoptionApply> {

    /**
     * 提交领养申请
     */
    void apply(AdoptionApplyDTO dto);

    /**
     * 查询我的申请列表
     */
    Page<AdoptionApply> queryMyPage(int page, int size);

    /**
     * 获取领养申请详情（用户端，校验归属权）
     */
    AdoptionApply getMyDetail(Long id);

    /**
     * 查询审核列表（管理端，支持分页+状态筛选）
     */
    Page<AdoptionApply> queryReviewPage(int page, int size, String status);

    Page<AdoptionApply> queryReviewPage(int page, int size, String status, String archiveResult);

    /**
     * 审核领养申请
     */
    void review(Long id, String status, String comment);

    /**
     * 签署协议（审核通过后进入终态）
     */
    void signAgreement(Long id);

    /** 安排家访 */
    void scheduleVisit(Long id, String visitTime, String visitNote, Long assigneeId);

    /** 家访通过/不通过 */
    void visitResult(Long id, boolean passed, String note);

    /** 用户电子签协议 */
    void userSignAgreement(Long id);

    /** 确认接宠 */
    void markPickedUp(Long id);

    /** 用户提交回访 */
    void submitFollowUp(Long id, String note, String images, String followType, String result);

    java.util.List<com.strayanimal.entity.AdoptionFollowUp> listFollowUps(Long id);

    void archiveAdoption(Long id, String note, String archiveResult);

    void updateArchive(Long id, String note, String archiveResult);

    /** 管理员完成回访/结案 */
    void completeAdoption(Long id, String note, String archiveResult);

    /**
     * 用户撤回待审核的申请
     */
    void cancelApply(Long id);

    /**
     * 批量审核领养申请
     */
    void batchReview(List<Long> ids, String status, String comment);
}
