package com.strayanimal.common.constant;

/**
 * 救助上报状态常量（CQ-1 收敛中文字面量）
 */
public final class RescueReportStatus {

    private RescueReportStatus() {
    }

    /** 待处理 */
    public static final String PENDING = "待处理";

    /** 处理中 */
    public static final String PROCESSING = "处理中";

    /** 已救助 */
    public static final String RESCUED = "已救助";

    /** 已结案 */
    public static final String CLOSED = "已结案";

    /** 无法处理 */
    public static final String UNRESOLVED = "无法处理";
}
