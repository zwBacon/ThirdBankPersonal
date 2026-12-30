package com.target.ydbank.gateway.filter;

import com.target.ydbank.gateway.support.GatewayHeaders;
import com.target.ydbank.iam.core.TraceIdUtil;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 过滤器链第 1 环：生成并透传 traceId。
 * <p>
 * traceId 由网关统一生成（不信任客户端传入值，避免日志伪造），
 * 写入请求头透传给下游服务，并写入响应头供前端排查。
 */
@Component
public class TraceIdFilter implements GlobalFilter, Ordered {

    /** 过滤器链顺序：位于访问日志之外、白名单之前 */
    public static final int ORDER = -900;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String traceId = TraceIdUtil.generate();
        exchange.getAttributes().put(GatewayHeaders.ATTR_TRACE_ID, traceId);
        exchange.getResponse().getHeaders().set(TraceIdUtil.TRACE_ID_HEADER, traceId);
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> headers.set(TraceIdUtil.TRACE_ID_HEADER, traceId))
                .build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
