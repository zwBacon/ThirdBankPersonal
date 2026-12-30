package com.target.ydbank.config.approval.enums;

/**
 * 审批委托状态，对应 plt_approval_delegate.status。
 */
public enum DelegateStatus {

    /** 生效 */
    ENABLED,

    /** 停用 */
    DISABLED,

    /** 已撤销 */
    REVOKED
}
