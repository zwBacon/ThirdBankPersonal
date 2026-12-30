package com.target.ydbank.product.enums;

/**
 * 产品台账可执行动作，随产品当前状态动态显隐。
 * <p>
 * 依据《产品中心》11.3：跳转续写草稿、发行补充、文件管理、提交审批、上下架、产品变更；
 * 「提交审批」仅在待审批且存在可用审批模板时出现。
 */
public enum ProductAction {

    /** 续写草稿 */
    EDIT,

    /** 发行信息补充 */
    ISSUE_FILL,

    /** 产品文件管理 */
    FILE_MANAGE,

    /** 提交审批（仅待审批且有可用模板） */
    SUBMIT_APPROVAL,

    /** 上架 */
    SHELF,

    /** 下架 */
    UNSHELF,

    /** 产品变更 */
    CHANGE
}
