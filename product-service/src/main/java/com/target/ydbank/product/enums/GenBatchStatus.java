package com.target.ydbank.product.enums;

/**
 * 文件生成批次状态，对应 prd_gen_batch.status（《附录 B.4》）。
 */
public enum GenBatchStatus {

    /** 待执行 */
    PENDING,

    /** 执行中 */
    RUNNING,

    /** 全部成功 */
    SUCCESS,

    /** 部分成功 */
    PARTIAL,

    /** 全部失败 */
    FAILED
}
