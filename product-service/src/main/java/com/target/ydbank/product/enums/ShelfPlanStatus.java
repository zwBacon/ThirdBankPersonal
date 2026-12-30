package com.target.ydbank.product.enums;

/**
 * 定时上下架计划状态，对应 prd_product_shelf_plan.status。
 */
public enum ShelfPlanStatus {

    /** 待执行 */
    PENDING,

    /** 已执行 */
    EXECUTED,

    /** 执行失败 */
    FAILED,

    /** 已取消 */
    CANCELED
}
