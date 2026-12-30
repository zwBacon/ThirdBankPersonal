package com.target.ydbank.config.approval.enums;

/**
 * 审批任务状态，对应 plt_approval_task.status。
 */
public enum TaskStatus {

    /** 待审批 */
    PENDING,

    /** 已通过 */
    APPROVED,

    /** 已拒绝 */
    REJECTED,

    /** 已退回 */
    RETURNED,

    /** 审批超时退回 */
    TIMEOUT_RETURNED,

    /** 已转办 */
    TRANSFERRED
}
