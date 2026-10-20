package com.strayanimal.common.constant;

/**
 * 领养申请状态常量
 */
public final class AdoptionApplyStatus {

    private AdoptionApplyStatus() {
    }

    public static final String PENDING = "待审核";
    public static final String APPROVED = "审核通过";
    public static final String VISITING = "家访中";
    public static final String VISIT_PASSED = "家访通过";
    public static final String AGREED = "已签署协议";
    public static final String PICKED_UP = "已接宠";
    public static final String FOLLOW_UP = "回访中";
    public static final String COMPLETED = "已完成";
    public static final String REJECTED = "已拒绝";
    public static final String CANCELLED = "已撤回";
}
