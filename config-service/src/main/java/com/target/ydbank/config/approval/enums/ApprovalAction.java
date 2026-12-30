package com.target.ydbank.config.approval.enums;

/**
 * 审批留痕动作，对应 plt_approval_history.action。
 */
public enum ApprovalAction {

    /** 提交 */
    SUBMIT,

    /** 通过 */
    APPROVE,

    /** 拒绝 */
    REJECT,

    /** 退回 */
    RETURN,

    /** 超时退回 */
    TIMEOUT_RETURN,

    /** 转办 */
    TRANSFER,

    /** 终止 */
    TERMINATE,

    /** 提醒 */
    REMIND
}
