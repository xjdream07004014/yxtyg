package com.jscm.yxtyg.common.constants;

/**
 * 工作量核定需求状态常量
 */
public final class WorkloadStatus {

    private WorkloadStatus() {
        // 禁止实例化
    }

    /** 待填写 */
    public static final String PENDING = "待填写";

    /** 已填写 */
    public static final String FILLED = "已填写";

    /** 已核定 */
    public static final String CONFIRMED = "已核定";
}
