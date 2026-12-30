package com.target.ydbank.product.enums;

/**
 * 文件生成明细状态，对应 prd_gen_detail.status。
 */
public enum GenDetailStatus {

    /** 待执行 */
    PENDING,

    /** 执行中 */
    RUNNING,

    /** 成功 */
    SUCCESS,

    /** 失败 */
    FAILED,

    /** 跳过 */
    SKIPPED
}
