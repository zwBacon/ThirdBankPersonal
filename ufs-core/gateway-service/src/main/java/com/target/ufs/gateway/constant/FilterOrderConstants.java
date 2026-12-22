package com.target.ufs.gateway.constant;

/**
 * 全局过滤器执行顺序常量。
 *
 * <p>职责：替代魔法数字，保证过滤器执行顺序可控、可读。</p>
 *
 * <p>执行顺序设计（v1.0.0，对齐 GATEWAY_SPEC 第 4 章）：</p>
 * <pre>
 *  1. CorsWebFilter              Order = Integer.MIN_VALUE（Spring 官方）
 *  2. TraceIdResponseHeaderFilter Order = TRACE      (-100)
 *  3. JwtAuthFilter              Order = AUTH       (-90)  ← 内含白名单判断
 *  4. AccessLogFilter            Order = ACCESS_LOG (-80)
 *  5. 路由转发（NettyRoutingFilter）
 * </pre>
 *
 * <p><b>v1.0.0 变更</b>：将原 TRACE=1 / ACCESS_LOG=2 / WHITELIST=100 / AUTH=200
 * 统一改为负数，理由：</p>
 * <ul>
 *     <li>NettyRoutingFilter 默认 Order 为 {@code Integer.MAX_VALUE}，正数区间易与
 *         Spring Cloud Gateway 内置过滤器（如 Retry、LoadBalancer）混序；</li>
 *     <li>负数区间明确表示"先于路由转发"，与 {@link org.springframework.core.Ordered}
 *         的语义一致；</li>
 *     <li>白名单并入 {@code JwtAuthFilter}，删除独立 {@code PathWhitelistFilter}，
 *         减少一次 exchange 属性读写。</li>
 * </ul>
 *
 * @author ufs-core
 * @version 1.0.0
 */
public final class FilterOrderConstants {

    private FilterOrderConstants() {
        throw new UnsupportedOperationException("常量类禁止实例化");
    }

    /**
     * TraceId 响应头过滤器顺序。
     *
     * <p>从 Micrometer Tracing 当前 Span 读取 traceId，写入响应头 {@code X-Trace-Id}，
     * 便于前端排查问题（与 FRONTEND_SPEC 4.1 的 {@code X-Trace-Id} 契约对齐）。</p>
     */
    public static final int TRACE = -100;

    /**
     * JWT 鉴权过滤器顺序。
     *
     * <p>包含白名单判断（原 {@code PathWhitelistFilter} 逻辑已合并），
     * 命中白名单直接放行；否则验签，失败返回 HTTP 401 + {@code G4010}。</p>
     */
    public static final int AUTH = -90;

    /**
     * 访问日志过滤器顺序。
     *
     * <p>位于鉴权之后，保证日志中可读取到 {@code ATTR_USER_ID}；
     * 通过 {@code doFinally} 在响应结束/取消/异常时统一记录。</p>
     */
    public static final int ACCESS_LOG = -80;
}
