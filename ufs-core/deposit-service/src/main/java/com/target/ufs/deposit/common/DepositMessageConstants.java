package com.target.ufs.deposit.common;

/**
 * 存款服务 业务消息常量
 */
public final class DepositMessageConstants {
    private DepositMessageConstants() {}

    // 账户相关
    public static final String ACCOUNT_NOT_EXIST = "账户不存在";
    public static final String ACCOUNT_STATUS_ABNORMAL_DEPOSIT = "账户状态异常，无法存款";
    public static final String ACCOUNT_STATUS_ABNORMAL_WITHDRAW = "账户状态异常，无法取款";
    public static final String ACCOUNT_STATUS_ABNORMAL_FREEZE = "账户状态异常，无法冻结";

    // 金额校验
    public static final String DEPOSIT_AMOUNT_MUST_BE_POSITIVE = "存款金额必须大于0";
    public static final String WITHDRAW_AMOUNT_MUST_BE_POSITIVE = "取款金额必须大于0";
    public static final String FREEZE_AMOUNT_MUST_BE_POSITIVE = "冻结金额必须大于0";
    public static final String UNFREEZE_AMOUNT_MUST_BE_POSITIVE = "解冻金额必须大于0";
    public static final String AVAIL_BALANCE_INSUFFICIENT = "可用余额不足";
    public static final String AVAIL_BALANCE_INSUFFICIENT_TO_FREEZE = "可用余额不足以冻结";
    public static final String FREEZE_AMOUNT_INSUFFICIENT = "冻结金额不足，无法解冻";

    // 操作失败
    public static final String DEPOSIT_FAILED_RETRY = "存款失败，请重试";
    public static final String WITHDRAW_FAILED_RETRY = "取款失败，请重试";
    public static final String FREEZE_FAILED_RETRY = "冻结失败，请重试";
    public static final String UNFREEZE_FAILED_RETRY = "解冻失败，请重试";
    public static final String OPEN_ACCOUNT_FAILED = "开户失败";
    public static final String UPDATE_FAILED_RETRY = "更新失败，可能数据已被修改，请刷新重试";
    public static final String DEPOSIT_OP_FAILED = "存款失败";
    public static final String WITHDRAW_OP_FAILED = "取款失败（可能余额不足或并发冲突）";
    public static final String FREEZE_OP_FAILED = "冻结失败";
    public static final String UNFREEZE_OP_FAILED = "解冻失败";
    public static final String CLOSE_ACCOUNT_FAILED = "销户失败";

    // 流水相关
    public static final String EVENT_NOT_EXIST = "流水不存在";
    public static final String GLOBAL_SN_NOT_FOUND = "未找到该全局流水号";
    public static final String CHANNEL_SN_NOT_FOUND = "未找到该渠道流水号";
    public static final String RECORD_EVENT_FAILED = "记录流水失败";
    public static final String REVERSE_FAILED = "冲正失败";
    public static final String GLOBAL_SN_NOT_BLANK = "全局流水号(globalSn)不能为空";
    public static final String ORIG_EVENT_NOT_EXIST = "原始流水不存在";
    public static final String ORIG_EVENT_ALREADY_REVERSED = "原始流水已被冲正，不可重复冲正";
    public static final String EVENT_NOT_MODIFIABLE = "交易流水不可修改，请使用冲正功能";
}
