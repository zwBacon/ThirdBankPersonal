package com.target.ydbank.gateway.filter;

import com.target.ydbank.gateway.domain.ApiResource;
import com.target.ydbank.gateway.domain.UserContext;
import com.target.ydbank.gateway.service.PermissionCacheService;
import com.target.ydbank.gateway.support.GatewayErrorWriter;
import com.target.ydbank.gateway.support.GatewayHeaders;
import com.target.ydbank.iam.core.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 过滤器链第 4 环：接口权限校验。
 * <p>
 * 依据《安全与认证》7.5：接口不存在返回 404；接口已停用返回 423（提示联系系统管理员）；
 * 无权限返回 403（提示前往配置中心角色管理配置接口权限）。超级管理员免校验。
 */
@Component
public class PermissionFilter implements GlobalFilter, Ordered {

    /** 过滤器链顺序：认证(-700) → 权限(-600) → 上下文(-500) */
    public static final int ORDER = -600;

    private static final Logger log = LoggerFactory.getLogger(PermissionFilter.class);

    private final PermissionCacheService permissionCacheService;

    private final GatewayErrorWriter errorWriter;

    public PermissionFilter(PermissionCacheService permissionCacheService, GatewayErrorWriter errorWriter) {
        this.permissionCacheService = permissionCacheService;
        this.errorWriter = errorWriter;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (Boolean.TRUE.equals(exchange.getAttribute(GatewayHeaders.ATTR_WHITE_LIST))) {
            return chain.filter(exchange);
        }
        UserContext context = exchange.getAttribute(GatewayHeaders.ATTR_USER_CONTEXT);
        if (context == null) {
            return chain.filter(exchange);
        }
        if (context.superAdmin()) {
            return chain.filter(exchange);
        }
        String method = exchange.getRequest().getMethod().name();
        String path = exchange.getRequest().getPath().value();
        return permissionCacheService.current().flatMap(snapshot -> {
            if (!snapshot.isReady()) {
                log.warn("权限缓存未就绪，跳过接口权限校验 path={}", path);
                return chain.filter(exchange);
            }
            ApiResource resource = snapshot.match(method, path);
            if (resource == null) {
                return errorWriter.write(exchange, HttpStatus.NOT_FOUND,
                        ErrorCode.API_NOT_FOUND, "接口不存在");
            }
            if (!resource.enabled()) {
                return errorWriter.write(exchange, HttpStatus.LOCKED,
                        ErrorCode.API_DISABLED, "接口已停用，请联系系统管理员");
            }
            if (!snapshot.permissionsOf(context.roleCode()).contains(resource.permCode())) {
                return errorWriter.write(exchange, HttpStatus.FORBIDDEN,
                        ErrorCode.NO_PERMISSION, "无操作权限，请前往配置中心角色管理配置接口权限");
            }
            exchange.getAttributes().put(GatewayHeaders.ATTR_MODULE_CODE, resource.moduleCode());
            return chain.filter(exchange);
        });
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
