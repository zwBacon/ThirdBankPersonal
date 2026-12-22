package com.target.ufs.deposit.common;

/**
 * 存款服务 API路径常量
 */
public final class DepositPathConstants {
    private DepositPathConstants() {}

    public static final String ACCOUNT_BASE = "/api/deposit/accounts";
    public static final String EVENT_BASE = "/api/deposit/events";
    public static final String PAGE = "/page";
    public static final String DETAIL = "/{acctId}";
    public static final String EVENT_DETAIL = "/{eventId}";
    public static final String OPEN = "/open";
    public static final String UPDATE = "/update";
    public static final String DEPOSIT = "/deposit";
    public static final String WITHDRAW = "/withdraw";
    public static final String FREEZE = "/freeze";
    public static final String UNFREEZE = "/unfreeze";
    public static final String CLOSE = "/close/{acctId}";
    public static final String BY_GLOBAL_SN = "/by-global-sn";
    public static final String BY_CHANNEL_SN = "/by-channel-sn";
    public static final String RECORD = "/record";
    public static final String REVERSE = "/reverse";
    public static final String ACCOUNT_DATE = "/account/{acctId}/date/{acctDate}";
    public static final String ACCOUNT_TIME_RANGE = "/account/{acctId}/time-range";
}
