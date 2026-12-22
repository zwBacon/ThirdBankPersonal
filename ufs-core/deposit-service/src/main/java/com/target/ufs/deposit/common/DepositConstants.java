package com.target.ufs.deposit.common;

/**
 * 存款服务 通用业务常量
 */
public final class DepositConstants {
    private DepositConstants() {}

    // 结果码
    public static final int SUCCESS_CODE = 200;
    public static final int ERROR_CODE = 500;
    public static final String SUCCESS_MSG = "success";

    // 逻辑删除
    public static final int LOGIC_NOT_DELETED = 0;
    public static final int LOGIC_DELETED = 1;
    public static final String LOGIC_NOT_DELETED_STR = "0";
    public static final String LOGIC_DELETED_STR = "1";

    // 乐观锁初始版本号
    public static final int INITIAL_VERSION = 1;

    // 密码标志默认值
    public static final int DEFAULT_PWD_FLAG = 1;

    // 冲正标志
    public static final int REVERSE_FLAG_NORMAL = 0;
    public static final int REVERSE_FLAG_REVERSED = 1;

    // 分页默认值
    public static final int DEFAULT_PAGE_NUM = 1;
    public static final int DEFAULT_PAGE_SIZE = 10;

    // 默认货币
    public static final String DEFAULT_CURRENCY = "CNY";

    // 空交易描述
    public static final String EMPTY_TXN_DESC = "";

    // 表名
    public static final String TABLE_DEP_ACCT_INFO = "dep_acct_info";
    public static final String TABLE_DEP_ACCT_EVENT = "dep_acct_event";

    // 列名
    public static final String COLUMN_IS_DELETED = "is_deleted";

    // 自动填充字段名
    public static final String FIELD_CREATE_TIME = "createTime";
}
