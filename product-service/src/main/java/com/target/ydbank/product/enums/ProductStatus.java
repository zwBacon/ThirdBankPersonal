package com.target.ydbank.product.enums;

import java.util.Locale;

/**
 * 产品状态，对应 prd_product.prod_status。
 * <p>
 * 依据《附录 B.1》产品状态机：草稿 → 申报待审 → 申报通过 → 发行补充中 → 发行待审 →
 * 发行通过 → 已上架 → 已下架 → 到期，另含无可用审批模板落地的「待审批」与变更审批中。
 */
public enum ProductStatus {

    /** 草稿：可反复保存与续写，产品代码可改 */
    DRAFT,

    /** 申报待审：已提交申报审批，产品代码锁定 */
    DECLARE_PENDING,

    /** 申报通过 */
    DECLARE_APPROVED,

    /** 发行补充中 */
    ISSUE_FILLING,

    /** 发行待审 */
    ISSUE_PENDING,

    /** 发行通过 */
    ISSUE_APPROVED,

    /** 已上架 */
    ON_SHELF,

    /** 已下架 */
    OFF_SHELF,

    /** 到期 */
    EXPIRED,

    /** 变更审批中 */
    CHANGING,

    /** 待审批：提交时无可用审批模板，可在台账手动提交 */
    PENDING_APPROVAL;

    /**
     * 规范化产品状态，非法值返回 null 由调用方判定。
     */
    public static ProductStatus parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
