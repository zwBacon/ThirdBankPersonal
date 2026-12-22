package com.target.ufs.gateway.constant;

/**
 * 网关通用业务常量。
 *
 * <p>职责：集中管理网关层通用常量，禁止在代码中散落魔法值。
 * Header 名称统一放 {@link GatewayHeaderConstants}，过滤器 Order 统一放 {@link FilterOrderConstants}。</p>
 *
 * <p>本类同时定义过滤器之间通过 {@code ServerWebExchange#getAttributes()} 传递数据的 Key。
 * 响应式栈下禁止使用 {@code ThreadLocal}，跨过滤器数据共享必须走 attributes。</p>
 *
 * @author ufs-core
 * @version 1.0.0
 */
public final class GatewayConstants {

    private GatewayConstants() {
        throw new UnsupportedOperationException("常量类禁止实例化");
    }

    /** 成功响应 code（HTTP 语义层，与 FRONTEND_SPEC 兼容旧字面量） */
    public static final String SUCCESS_CODE = "200";

    /** 失败响应 code（HTTP 语义层，与 FRONTEND_SPEC 兼容旧字面量） */
    public static final String ERROR_CODE = "500";

    /** Bearer Token 前缀 */
    public static final String BEARER_PREFIX = "Bearer ";

    /** Bearer Token 前缀长度 */
    public static final int BEARER_PREFIX_LENGTH = BEARER_PREFIX.length();

    /** MDC 中 traceId 的 key（与产品中心 AuditLogAspect 对齐） */
    public static final String TRACE_ID_MDC_KEY = "traceId";

    /** 未知 IP 占位符 */
    public static final String IP_UNKNOWN = "unknown";

    /** 本机 IPv4 */
    public static final String LOCALHOST_IPV4 = "127.0.0.1";

    /** 本机 IPv6 */
    public static final String LOCALHOST_IPV6 = "0:0:0:0:0:0:0:1";

    /** X-Forwarded-For 多级代理分隔符 */
    public static final String FORWARDED_FOR_SEPARATOR = ",";

    /** 多角色拼接分隔符（X-User-Role 单 header 承载多角色） */
    public static final String ROLE_SEPARATOR = ",";

    // ==================== exchange attributes keys ====================

    /** 请求开始时间（毫秒），由 AccessLogFilter 写入 */
    public static final String ATTR_START_TIME = "gateway.startTime";

    /** 当前登录用户 ID，由 JwtAuthFilter 验签成功后写入，供 AccessLogFilter 读取 */
    public static final String ATTR_USER_ID = "gateway.userId";

    /** 当前请求 traceId 快照，由 AccessLogFilter 写入 */
    public static final String ATTR_TRACE_ID = "gateway.traceId";

    /**
     * 白名单放行标记，由 {@code JwtAuthFilter} 内部写入并立即消费。
     *
     * <p><b>v1.0.0 变更</b>：原 {@code PathWhitelistFilter} 已删除，白名单逻辑并入
     * {@code JwtAuthFilter}；本 Key 保留仅为兼容旧日志检索，新代码禁止依赖它做跨过滤器传递。</p>
     *
     * @deprecated 白名单已内联至 {@code JwtAuthFilter}，新代码禁止使用
     */
    @Deprecated(since = "1.0.0")
    public static final String ATTR_SKIP_AUTH = "gateway.skipAuth";
}
