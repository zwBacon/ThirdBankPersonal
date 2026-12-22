package com.target.ufs.product.common.constants;

/**
 * 三维状态机常量（BACKEND_V2 §5）。
 * <p>状态码中文一律走字典；此处仅保留无字典来源的「阻断环节」文案。</p>
 */
public final class ProductStateConstants {

    private ProductStateConstants() {}

    /** 阻断环节：待研发准入审批 */
    public static final String BLOCKING_RESEARCH_APPROVAL = "待研发准入审批";
    /** 阻断环节：待发行准入审批 */
    public static final String BLOCKING_ISSUE_APPROVAL = "待发行准入审批";

    /** 默认目录编码（未分类） */
    public static final String DEFAULT_CATALOG_CODE = "CAT_UNCLASSIFIED";

    /** 参数快照类型 */
    public static final String SNAPSHOT_CURRENT = "CURRENT";
    public static final String SNAPSHOT_APPROVAL_LOCKED = "APPROVAL_LOCKED";
    public static final String SNAPSHOT_CHANGE = "CHANGE";
    public static final String SNAPSHOT_ROLLBACK = "ROLLBACK";

    /** 1 份说明书 */
    public static final String DOC_TYPE_SPEC = "DOC_SPEC";
}
