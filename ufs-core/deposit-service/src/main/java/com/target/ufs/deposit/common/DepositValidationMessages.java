package com.target.ufs.deposit.common;

/**
 * 存款服务 参数校验消息常量
 */
public final class DepositValidationMessages {
    private DepositValidationMessages() {}

    public static final String PROD_ID_NOT_NULL = "产品ID不能为空";
    public static final String EXEC_RATE_NOT_NULL = "执行利率不能为空";
    public static final String RATE_MUST_BE_POSITIVE = "利率必须大于0";
    public static final String OPEN_ORG_ID_NOT_NULL = "开户机构不能为空";
    public static final String OPEN_TIME_NOT_NULL = "开户时间不能为空";
    public static final String VALUE_DATE_NOT_NULL = "起息日不能为空";
    public static final String ACCT_ID_NOT_NULL = "账户ID不能为空";
    public static final String AMOUNT_NOT_NULL = "金额不能为空";
    public static final String AMOUNT_MUST_BE_POSITIVE = "金额必须大于0";
    public static final String FREEZE_AMOUNT_NOT_NULL = "冻结金额不能为空";
    public static final String FREEZE_AMOUNT_MUST_BE_POSITIVE = "冻结金额必须大于0";
    public static final String EVENT_TYPE_NOT_NULL = "事件类型不能为空";
    public static final String DC_FLAG_NOT_BLANK = "借贷标志不能为空";
    public static final String TXN_AMT_NOT_NULL = "交易金额不能为空";
    public static final String BAL_BEFORE_NOT_NULL = "交易前余额不能为空";
    public static final String BAL_AFTER_NOT_NULL = "交易后余额不能为空";
    public static final String CHANNEL_SN_NOT_BLANK = "渠道流水号不能为空";
    public static final String ACCT_DATE_NOT_NULL = "会计日期不能为空";
    public static final String GLOBAL_SN_NOT_BLANK = "全局流水号不能为空";
}
