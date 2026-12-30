package com.target.ydbank.gateway.filter;

import com.target.ydbank.gateway.domain.UserContext;
import com.target.ydbank.gateway.service.TokenService;
import com.target.ydbank.gateway.support.GatewayErrorWriter;
import com.target.ydbank.gateway.support.GatewayHeaders;
import com.target.ydbank.iam.core.ErrorCode;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 过滤器链第 3 环：认证。
 * <p>
 * 提取 accessToken → 校验 JWT 签名与有效期 → 查询 Redis 黑名单 → 解析用户上下文。
 * 令牌异常由全局异常处理统一返回 401。
 */
@Component
public class AuthFilter implements GlobalFilter, Ordered {

    /** 过滤器链顺序：白名单(-800) → 认证(-700) → 权限(-600) */
    public static final int ORDER = -700;

    private static final String BEARER_PREFIX = "Bearer ";

    private final TokenService tokenService;

    private final GatewayErrorWriter errorWriter;

    public AuthFilter(TokenService tokenService, GatewayErrorWriter errorWriter) {
        this.tokenService = tokenService;
        this.errorWriter = errorWriter;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (Boolean.TRUE.equals(exchange.getAttribute(GatewayHeaders.ATTR_WHITE_LIST))) {
            return chain.filter(exchange);
        }
        String token = resolveToken(exchange.getRequest());
        if (token == null) {
            return errorWriter.write(exchange, HttpStatus.UNAUTHORIZED,
                    ErrorCode.UNAUTHENTICATED, "未登录或登录已失效，请重新登录");
        }
        UserContext context = tokenService.parse(token);
        return tokenService.isBlacklisted(context.tokenId())
                .flatMap(blacklisted -> {
                    if (Boolean.TRUE.equals(blacklisted)) {
                        return errorWriter.write(exchange, HttpStatus.UNAUTHORIZED,
                                ErrorCode.SESSION_EXPIRED, "登录状态已失效，请重新登录");
                    }
                    exchange.getAttributes().put(GatewayHeaders.ATTR_USER_CONTEXT, context);
                    return chain.filter(exchange);
                });
    }

    private static String resolveToken(ServerHttpRequest request) {
        HttpHeaders headers = request.getHeaders();
        String authorization = headers.getFirst(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(authorization)
                && authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            String token = authorization.substring(BEARER_PREFIX.length()).trim();
            if (StringUtils.hasText(token)) {
                return token;
            }
        }
        String accessToken = headers.getFirst(GatewayHeaders.ACCESS_TOKEN);
        return StringUtils.hasText(accessToken) ? accessToken.trim() : null;
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
