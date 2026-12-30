package com.target.ydbank.gateway.filter;

import com.target.ydbank.gateway.config.GatewayProperties;
import com.target.ydbank.gateway.support.GatewayHeaders;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 过滤器链第 2 环：白名单放行。
 * <p>
 * 白名单路径由 Nacos 配置下发，命中后跳过认证与接口权限校验；
 * 跨域预检请求（OPTIONS）同样放行。
 */
@Component
public class WhiteListFilter implements GlobalFilter, Ordered {

    /** 过滤器链顺序：TraceId(-900) → 白名单(-800) → 认证(-700) → 权限(-600) → 上下文(-500) */
    public static final int ORDER = -800;

    private static final Logger log = LoggerFactory.getLogger(WhiteListFilter.class);

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private final GatewayProperties gatewayProperties;

    public WhiteListFilter(GatewayProperties gatewayProperties) {
        this.gatewayProperties = gatewayProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        boolean whiteListed = match(exchange, path);
        exchange.getAttributes().put(GatewayHeaders.ATTR_WHITE_LIST, whiteListed);
        if (whiteListed) {
            log.debug("白名单放行 path={}", path);
        }
        return chain.filter(exchange);
    }

    private boolean match(ServerWebExchange exchange, String path) {
        if (HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
            return true;
        }
        List<String> whiteList = gatewayProperties.getWhiteList();
        if (whiteList == null || whiteList.isEmpty()) {
            return false;
        }
        for (String pattern : whiteList) {
            if (PATH_MATCHER.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
