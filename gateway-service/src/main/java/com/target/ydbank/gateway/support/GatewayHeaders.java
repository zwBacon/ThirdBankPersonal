package com.target.ydbank.gateway.support;

import java.util.List;

/**
 * 网关请求头、交换属性常量。
 * <p>
 * 用户上下文请求头由网关签发并签名，下游服务禁止信任前端传入的同名请求头；
 * 网关在 {@code ContextFilter} 中先移除所有同名请求头，再写入签名后的上下文。
 */
public final class GatewayHeaders {

    /** 令牌请求头：兼容 Authorization: Bearer 与 accessToken 直传 */
    public static final String ACCESS_TOKEN = "accessToken";

    /** 用户 ID */
    public static final String USER_ID = "X-User-Id";

    /** 角色编码 */
    public static final String ROLE_CODE = "X-Role-Code";

    /** 超级管理员标识：1-是 / 0-否 */
    public static final String SUPER_ADMIN = "X-Super-Admin";

    /** 可管理模块范围，逗号分隔 */
    public static final String MODULE_SCOPES = "X-Module-Scopes";

    /** 请求归属模块编码 */
    public static final String MODULE_CODE = "X-Module-Code";

    /** 上下文签发时间戳（毫秒） */
    public static final String CONTEXT_TIMESTAMP = "X-Context-Timestamp";

    /** 上下文签名：HMAC-SHA256 十六进制小写 */
    public static final String CONTEXT_SIGNATURE = "X-Context-Signature";

    /** 全部上下文请求头，转发前必须整体移除 */
    public static final List<String> CONTEXT_HEADERS = List.of(
            USER_ID, ROLE_CODE, SUPER_ADMIN, MODULE_SCOPES, MODULE_CODE,
            CONTEXT_TIMESTAMP, CONTEXT_SIGNATURE);

    /** 交换属性：全链路 traceId */
    public static final String ATTR_TRACE_ID = "ydbank.traceId";

    /** 交换属性：当前登录用户上下文 */
    public static final String ATTR_USER_CONTEXT = "ydbank.userContext";

    /** 交换属性：请求归属模块编码 */
    public static final String ATTR_MODULE_CODE = "ydbank.moduleCode";

    /** 交换属性：是否命中白名单 */
    public static final String ATTR_WHITE_LIST = "ydbank.whiteList";

    private GatewayHeaders() {
    }
}
