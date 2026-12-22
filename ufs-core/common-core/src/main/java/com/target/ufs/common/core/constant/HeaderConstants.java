package com.target.ufs.common.core.constant;

/**
 * 网关透传 Header 常量（C8，合并原产品中心 {@code HeaderConstants} + {@code TraceConstants}）。
 *
 * <p><b>与 GATEWAY_SPEC v1.1.1 5.5.1 严格一致</b>（值不得修改）。</p>
 *
 * <p><b>合并说明</b>：原 {@code TraceConstants.TRACE_ID_HEADER} 已并入本类 {@link #X_TRACE_ID}；
 * 原 {@code TraceConstants.TRACE_ID_MDC_KEY} 已并入本类 {@link #TRACE_ID_MDC_KEY}；
 * 迁移后产品中心 {@code TraceConstants} 应删除。</p>
 *
 * @author ufs-core
 */
public final class HeaderConstants {

    private HeaderConstants() {
        throw new UnsupportedOperationException("常量类禁止实例化");
    }

    /** 鉴权头（Bearer Token，由网关解析，下游不直接读）。 */
    public static final String AUTHORIZATION = "Authorization";

    /** 用户 ID（网关验签后注入，数字字符串）。 */
    public static final String X_USER_ID = "X-User-Id";

    /** 用户名（网关 UTF-8 URL 编码写入，下游必须 {@link com.target.ufs.common.core.util.GatewayHeaderUtils#decodeUserName}）。 */
    public static final String X_USER_NAME = "X-User-Name";

    /** 角色列表（逗号分隔，如 {@code "ADMIN,USER"}）。 */
    public static final String X_USER_ROLE = "X-User-Role";

    /** 链路追踪 ID（请求/响应头名，网关透传）。 */
    public static final String X_TRACE_ID = "X-Trace-Id";

    /** 链路追踪 ID 的 MDC key（{@code Result} / {@code GlobalExceptionHandler} / 审计统一读取）。 */
    public static final String TRACE_ID_MDC_KEY = "traceId";
}
