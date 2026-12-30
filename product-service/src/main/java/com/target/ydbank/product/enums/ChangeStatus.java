package com.target.ydbank.product.enums;

/**
 * 产品版本变更状态，对应 prd_product_version.change_status。
 */
public enum ChangeStatus {

    /** 草稿 */
    DRAFT,

    /** 审批中 */
    APPROVING,

    /** 已生效 */
    EFFECTIVE,

    /** 已拒绝 */
    REJECTED
}
