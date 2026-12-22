package com.target.ufs.product.common;

/**
 * 产品服务 通用业务常量。
 * <p>分页大小、操作人、阈值等业务参数请从
 * {@link com.target.ufs.product.config.properties.ProductBizProperties} 读取；</p>
 * <p>此类仅保留 DDL 相关常量、协议常量、默认值兜底。</p>
 *
 * <p>v2.0.0 变更：</p>
 * <ul>
 *   <li>新增 {@link #BIZ_TYPE_PRODUCT}（审计追加用，§11.7 / §11.8）</li>
 *   <li>新增 5 张表名（4 特性集 + 版本表，v2.0.0 表结构重构）</li>
 *   <li>{@link #SUCCESS_CODE_STR} / {@link #ERROR_CODE_STR} 标 {@code @Deprecated}（bank-common 的 CommonConstants 承接，过渡期保留）</li>
 * </ul>
 */
public final class ProductConstants {
    private ProductConstants() {}

    /* ========== 逻辑删除 ========== */
    public static final int LOGIC_NOT_DELETED = 0;
    public static final int LOGIC_DELETED = 1;
    public static final String LOGIC_NOT_DELETED_STR = "0";
    public static final String LOGIC_DELETED_STR = "1";

    /* ========== 乐观锁初始版本号 ========== */
    public static final int INITIAL_VERSION = 1;

    public static final String INITIAL_STRING_VERSION = "V1.0";

    /* ========== 默认值 ========== */
    public static final String DEFAULT_CURRENCY = "CNY";
        /** 国际通用货币白名单（与前端常量 + 字典 INTERNATIONAL_CURRENCY 保持一致） */
    public static final java.util.Set<String> SUPPORTED_CURRENCIES =
            java.util.Set.of("CNY", "USD", "EUR", "GBP", "JPY", "CHF", "RUB");
    public static final String DEFAULT_RISK_LEVEL = "R1";

    /* ========== 审计业务类型（v2.0.0 新增） ========== */
    /** 产品主业务类型（审计追加时 bizType=PRODUCT，§11.7 / §11.8） */
    public static final String BIZ_TYPE_PRODUCT = "PRODUCT";

    public static final String TEMPLATE_INIT_STATUS = "PUBLISHED";

    /* ========== 表名 ========== */
    public static final String TABLE_PROD = "aurum_product";
    public static final String TABLE_PROD_FAQ = "aurum_product_faq";
    public static final String TABLE_DICT_ITEM = "aurum_dict_item";
    public static final String TABLE_DICT_TYPE = "aurum_dict_type";

    /* ========== v2.0.0 新增表名 ========== */
    public static final String TABLE_FEATURE_BIZ = "aurum_product_feature_biz";
    public static final String TABLE_FEATURE_ISSUER = "aurum_product_feature_issuer";
    public static final String TABLE_FEATURE_COMPLIANCE = "aurum_product_feature_compliance";
    public static final String TABLE_FEATURE_DEPOSIT = "aurum_product_feature_deposit";
    public static final String TABLE_PRODUCT_VERSION = "aurum_product_version";

    /* ========== 自动填充字段名 ========== */
    public static final String FIELD_CREATED_BY = "createdBy";
    public static final String FIELD_CREATED_AT = "createdAt";
    public static final String FIELD_UPDATED_BY = "updatedBy";
    public static final String FIELD_UPDATED_AT = "updatedAt";
    public static final String FIELD_VERSION = "version";
    public static final String FIELD_DELETED_FLAG = "deletedFlag";
}
