package com.target.ydbank.product.enums;

/**
 * 上下架操作类型，对应 prd_product_shelf_log.operate_type。
 * <p>
 * 依据《产品中心》11.8：上架、下架、渠道发布与渠道下线均需留痕。
 */
public enum ShelfOperateType {

    /** 上架 */
    SHELF,

    /** 下架 */
    UNSHELF,

    /** 渠道发布 */
    CHANNEL_PUBLISH,

    /** 渠道下线 */
    CHANNEL_OFFLINE
}
