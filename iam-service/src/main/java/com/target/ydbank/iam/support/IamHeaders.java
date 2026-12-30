package com.target.ydbank.iam.support;

/**
 * 网关签发的用户上下文请求头，与 gateway-service 的 GatewayHeaders 保持一致。
 * <p>
 * 依据《安全与认证》7.8：服务内禁止信任前端传入的 userId、roleCode、moduleCode。
 */
public final class IamHeaders {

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

    private IamHeaders() {
    }
}
