package com.target.ufs.customer.common;

/**
 * 客户服务 通用业务常量
 */
public final class CustomerConstants {
    private CustomerConstants() {}

    // 结果码
    public static final int SUCCESS_CODE = 200;
    public static final int ERROR_CODE = 500;
    public static final String SUCCESS_MSG = "success";

    // 逻辑删除
    public static final int LOGIC_NOT_DELETED = 0;
    public static final int LOGIC_DELETED = 1;

    // 逻辑删除字符串值（用于注解）
    public static final String LOGIC_NOT_DELETED_STR = "0";
    public static final String LOGIC_DELETED_STR = "1";

    // 乐观锁初始版本号
    public static final int INITIAL_VERSION = 1;

    // 默认国家代码
    public static final String DEFAULT_COUNTRY_CODE = "CN";

    // 默认分页参数
    public static final int DEFAULT_PAGE_NUM = 1;
    public static final int DEFAULT_PAGE_SIZE = 10;

    // 默认业务标志
    public static final int DEFAULT_KYC_FLAG = 0;
    public static final int DEFAULT_ECIF_SYNC_FLAG = 0;
    public static final int DEFAULT_TAX_RESIDENT = 1;
    public static final int DEFAULT_RISK_LEVEL = 1;

    // 自动填充字段名
    public static final String FIELD_CREATE_TIME = "createTime";
    public static final String FIELD_UPDATE_TIME = "updateTime";

    // 表名
    public static final String TABLE_CUST_BASE_INFO = "cust_base_info";
    public static final String TABLE_CUST_ACCT_REL = "cust_acct_rel";

    // 列名
    public static final String COLUMN_IS_DELETED = "is_deleted";
    public static final String COLUMN_IS_PRIMARY = "is_primary";
}
