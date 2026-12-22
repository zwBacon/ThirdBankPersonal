package com.target.ufs.gateway.filter.trace;

import com.target.ufs.gateway.constant.FilterOrderConstants;
import com.target.ufs.common.core.constant.HeaderConstants;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * TraceId 响应头回写过滤器。
 *
 * <p>职责：从 Micrometer Tracing 当前 Span 中读取 traceId，
 * 写入响应头 {@code X-Trace-Id}，方便前端/联调排查问题。
 * 与 FRONTEND_SPEC 4.1 {@code request.ts} 的 {@code x-trace-id} 响应头读取对齐。</p>
 *
 * <p>执行顺序：{@link FilterOrderConstants#TRACE}（-100），
 * 位于 CorsWebFilter（Order = Integer.MIN_VALUE）之后、JwtAuthFilter（-90）之前。</p>
 *
 * <p>注意：</p>
 * <ul>
 *     <li>Brave 已自动向 MDC 注入 traceId，本类不负责 MDC；</li>
 *     <li>不得使用 {@code ThreadLocal}；</li>
 *     <li>不得抛 {@code RuntimeException}，失败时静默跳过，由 AccessLogFilter 兜底记录。</li>
 * </ul>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TraceIdResponseHeaderFilter implements GlobalFilter, Ordered {

    private final Tracer tracer;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        Span span = tracer.currentSpan();
        if (span != null) {
            exchange.getResponse().getHeaders()
                    .set(HeaderConstants.X_TRACE_ID, span.context().traceId());
        } else {
            // 理论上 GlobalFilter 执行时 span 已由 ServerHttpObservationFilter 建立；
            // 兜底：在响应提交前再尝试一次，避免极端场景丢失 traceId
            exchange.getResponse().beforeCommit(() -> {
                Span current = tracer.currentSpan();
                if (current != null) {
                    exchange.getResponse().getHeaders()
                            .set(HeaderConstants.X_TRACE_ID, current.context().traceId());
                }
                return Mono.empty();
            });
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return FilterOrderConstants.TRACE;
    }
}
