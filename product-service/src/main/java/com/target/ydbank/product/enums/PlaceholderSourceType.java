package com.target.ydbank.product.enums;

/**
 * 占位符取数来源，对应 prd_doc_placeholder.source_type（《产品中心》11.6）。
 */
public enum PlaceholderSourceType {

    /** 取数脚本输出字段 */
    SCRIPT,

    /** 产品字段 */
    FIELD,

    /** 常量（取默认值） */
    CONSTANT
}
