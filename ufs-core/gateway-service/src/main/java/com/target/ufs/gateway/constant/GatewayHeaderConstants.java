package com.target.ufs.gateway.constant;

/**
 * 网关契约 Header 常量。
 *
 * <p>职责：定义网关向下游透传的身份 Header，与 common-core
 * {@code HeaderConstants} 值保持完全一致；同时补齐 GATEWAY_SPEC v1.1.3
 * 要求的 {@code X-User-Org-Code} 与 {@code X-User-Permissions}。</p>
 *
 * <p><b>契约红线</b>：本类中的常量值必须与 common-core
 * {@code HeaderConstants} 逐字一致，否则下游读取不到。</p>
 *
 * @author ufs-core
 * @version 1.1.3
 */
public final class GatewayHeaderConstants {

    private GatewayHeaderConstants() {
        throw new UnsupportedOperationException("常量类禁止实例化");
    }

    /** 认证头 */
    public static final String AUTHORIZATION = "Authorization";

    /** 用户 ID */
    public static final String X_USER_ID = "X-User-Id";

    /** 用户名（UTF-8 URL 编码，下游必须解码） */
    public static final String X_USER_NAME = "X-User-Name";

    /** 用户角色（逗号分隔） */
    public static final String X_USER_ROLE = "X-User-Role";

    /** 用户归属机构编码（数据权限过滤，ASCII 直接读） */
    public static final String X_USER_ORG_CODE = "X-User-Org-Code";

    /** 用户权限码列表（逗号分隔，ASCII 直接读） */
    public static final String X_USER_PERMISSIONS = "X-User-Permissions";

    /** 链路追踪 ID */
    public static final String X_TRACE_ID = "X-Trace-Id";
}
