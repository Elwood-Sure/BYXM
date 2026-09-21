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

    /**
     * 审核领养申请
     */
    void review(Long id, String status, String comment);

    /**
     * 签署协议（审核通过后进入终态）
     */
    void signAgreement(Long id);

    /**
     * 用户撤回待审核的申请
     */
    void cancelApply(Long id);

    /**
     * 批量审核领养申请
     */
    void batchReview(List<Long> ids, String status, String comment);
}
