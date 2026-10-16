package com.strayanimal.common.constant;

/**
 * 领养申请状态常量（CQ-1 收敛中文字面量）
 */
public final class AdoptionApplyStatus {

    private AdoptionApplyStatus() {
    }

    /** 待审核 */
    public static final String PENDING = "待审核";

    /** 审核通过 */
    public static final String APPROVED = "审核通过";

    /** 已拒绝 */
    public static final String REJECTED = "已拒绝";

    /** 已签署协议 */
    public static final String AGREED = "已签署协议";

    /** 已撤回（用户主动撤回，终态） */
    public static final String CANCELLED = "已撤回";
}
