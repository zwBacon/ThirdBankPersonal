package com.target.ufs.customer.common;

/**
 * 客户服务 API路径常量
 */
public final class CustomerPathConstants {
    private CustomerPathConstants() {}

    public static final String BASE_INFO = "/api/customer/base-info";
    public static final String ACCOUNT_RELATIONS = "/api/customer/account-relations";
    public static final String PAGE = "/page";
    public static final String DETAIL = "/{custId}";
    public static final String REL_DETAIL = "/{relId}";
    public static final String ADD = "/add";
    public static final String UPDATE = "/update";
    public static final String BY_ID = "/by-id";
    public static final String BIND = "/bind";
    public static final String UNBIND = "/unbind/{relId}";
    public static final String AUTH_PERMS = "/auth-perms";
    public static final String DAILY_LIMIT = "/daily-limit";
    public static final String BY_CUSTOMER = "/customer/{custId}";
    public static final String BY_ACCOUNT = "/account/{acctId}";
}
