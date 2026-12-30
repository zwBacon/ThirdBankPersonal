package com.target.ydbank.product.enums;

/**
 * 产品版本变更类型，对应 prd_product_version.change_type。
 */
public enum ChangeType {

    /** 创建 */
    CREATE,

    /** 申报 */
    DECLARE,

    /** 发行 */
    ISSUE,

    /** 存续期变更 */
    CHANGE,

    /** 强制变更（超级管理员通道） */
    FORCE
}
