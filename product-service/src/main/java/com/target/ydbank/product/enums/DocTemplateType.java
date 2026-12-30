package com.target.ydbank.product.enums;

/**
 * 文档模板类型，对应 prd_doc_template.template_type（《产品中心》11.6）。
 */
public enum DocTemplateType {

    /** 可生成：按占位符取数渲染生成产品附件 */
    GENERATABLE,

    /** 固定文件：仅登记与下载，不参与生成 */
    FIXED
}
