package com.target.ydbank.gateway.filter;

import com.target.ydbank.gateway.domain.UserContext;
import com.target.ydbank.gateway.support.ContextSigner;
import com.target.ydbank.gateway.support.GatewayHeaders;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 过滤器链第 5 环：注入用户上下文与 module_code。
 * <p>
 * 先移除客户端传入的全部上下文请求头，再写入网关签发并签名的上下文，
 * 下游服务只认网关签名，禁止信任前端传入的 userId、roleCode、moduleCode。
 */
@Component
public class ContextFilter implements GlobalFilter, Ordered {

    /** 过滤器链顺序：权限(-600) → 上下文(-500) → 访问日志 */
    public static final int ORDER = -500;

    private static final String MODULE_CODE_METADATA = "moduleCode";

    private final ContextSigner contextSigner;

    public ContextFilter(ContextSigner contextSigner) {
        this.contextSigner = contextSigner;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        UserContext context = exchange.getAttribute(GatewayHeaders.ATTR_USER_CONTEXT);
        String moduleCode = resolveModuleCode(exchange);
        if (StringUtils.hasText(moduleCode)) {
            exchange.getAttributes().put(GatewayHeaders.ATTR_MODULE_CODE, moduleCode);
        }
        if (context == null) {
            ServerHttpRequest stripped = exchange.getRequest().mutate()
                    .headers(headers -> GatewayHeaders.CONTEXT_HEADERS.forEach(headers::remove))
                    .build();
            return chain.filter(exchange.mutate().request(stripped).build());
        }
        long timestamp = System.currentTimeMillis();
        String signature = contextSigner.sign(contextSigner.canonical(context, moduleCode, timestamp));
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    GatewayHeaders.CONTEXT_HEADERS.forEach(headers::remove);
                    headers.set(GatewayHeaders.USER_ID, String.valueOf(context.userId()));
                    headers.set(GatewayHeaders.ROLE_CODE, nullSafe(context.roleCode()));
                    headers.set(GatewayHeaders.SUPER_ADMIN, context.superAdmin() ? "1" : "0");
                    headers.set(GatewayHeaders.MODULE_SCOPES, context.moduleScopesText());
                    if (StringUtils.hasText(moduleCode)) {
                        headers.set(GatewayHeaders.MODULE_CODE, moduleCode);
                    }
                    headers.set(GatewayHeaders.CONTEXT_TIMESTAMP, String.valueOf(timestamp));
                    headers.set(GatewayHeaders.CONTEXT_SIGNATURE, signature);
                })
                .build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    /**
     * 优先使用权限资源归属的模块，其次取路由元数据中声明的模块。
     */
    private static String resolveModuleCode(ServerWebExchange exchange) {
        String moduleCode = exchange.getAttribute(GatewayHeaders.ATTR_MODULE_CODE);
        if (StringUtils.hasText(moduleCode)) {
            return moduleCode;
        }
        Object routeAttribute = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        if (routeAttribute instanceof Route route) {
            Object metadata = route.getMetadata().get(MODULE_CODE_METADATA);
            if (metadata != null && StringUtils.hasText(String.valueOf(metadata))) {
                return String.valueOf(metadata);
            }
        }
        return null;
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
