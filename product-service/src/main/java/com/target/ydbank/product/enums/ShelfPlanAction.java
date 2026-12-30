package com.target.ydbank.product.enums;

/**
 * 定时上下架计划动作，对应 prd_product_shelf_plan.plan_action。
 */
public enum ShelfPlanAction {

    /** 定时上架 */
    SHELF,

    /** 定时下架 */
    UNSHELF;

    /**
     * 解析计划动作，非法值返回 null。
     */
    public static ShelfPlanAction parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (ShelfPlanAction action : values()) {
            if (action.name().equals(value.trim())) {
                return action;
            }
        }
        return null;
    }
}
