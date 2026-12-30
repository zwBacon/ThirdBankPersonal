package com.target.ydbank.product.support;

/**
 * 产品中心常量：模块编码与审批业务类型（与配置中心审批引擎约定一致）。
 */
public final class ProductConstants {

    /** 所属模块编码，平台能力数据按该编码隔离（R-021） */
    public static final String MODULE_CODE = "PRODUCT";

    /** 申报审批业务类型 */
    public static final String BIZ_TYPE_DECLARE = "PRODUCT_DECLARE";

    /** 申报审批单文件业务类型 */
    public static final String BIZ_TYPE_APPROVAL_FILE = "PRODUCT_DECLARE_APPROVAL";

    /** 发行审批业务类型 */
    public static final String BIZ_TYPE_ISSUE = "PRODUCT_ISSUE";

    /** 产品变更审批业务类型 */
    public static final String BIZ_TYPE_CHANGE = "PRODUCT_CHANGE";

    /** 发行审批单文件业务类型 */
    public static final String BIZ_TYPE_ISSUE_APPROVAL_FILE = "PRODUCT_ISSUE_APPROVAL";

    /** 产品附件生成业务类型 */
    public static final String BIZ_TYPE_ATTACHMENT = "PRODUCT_ATTACHMENT";

    /** 文档模板文件业务类型 */
    public static final String BIZ_TYPE_DOC_TEMPLATE = "PRODUCT_DOC_TEMPLATE";

    /** 申报审批单文件编码前缀，拼接产品 ID */
    public static final String FILE_CODE_DECLARE_APPROVAL = "PRODUCT_DECLARE_APPROVAL_";

    /** 发行审批单文件编码前缀，拼接产品 ID */
    public static final String FILE_CODE_ISSUE_APPROVAL = "PRODUCT_ISSUE_APPROVAL_";

    /** 产品附件文件编码前缀，拼接产品 ID 与附件编码 */
    public static final String FILE_CODE_ATTACHMENT = "PRODUCT_ATTACHMENT_";

    /** 文档模板文件编码前缀，拼接模板 ID */
    public static final String FILE_CODE_DOC_TEMPLATE = "PRODUCT_DOC_TEMPLATE_";

    private ProductConstants() {
    }
}
