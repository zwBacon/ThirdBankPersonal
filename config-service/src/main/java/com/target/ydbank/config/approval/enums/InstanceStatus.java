package com.target.ydbank.config.approval.enums;

/**
 * 审批实例状态，对应 plt_approval_instance.status。
 */
public enum InstanceStatus {

    /** 待提交：无可用模板时业务数据已保存，等待在台账手动提交（R-017） */
    PENDING_SUBMIT,

    /** 审批中 */
    APPROVING,

    /** 已通过 */
    APPROVED,

    /** 已拒绝 */
    REJECTED,

    /** 审批超时退回，需手动重新提交 */
    TIMEOUT_RETURNED,

    /** 已终止 */
    TERMINATED
}
