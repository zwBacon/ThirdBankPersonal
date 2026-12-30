package com.target.ydbank.gateway.domain;

/**
 * 接口权限资源，来自 Redis 权限资源缓存。
 *
 * @param method      HTTP 方法，{@code *} 表示不限
 * @param pathPattern 路径模式，支持 Ant 风格通配
 * @param permCode    权限码
 * @param apiName     接口名称
 * @param status      状态：ENABLED-启用 / DISABLED-停用
 * @param moduleCode  所属模块编码
 */
public record ApiResource(String method,
                          String pathPattern,
                          String permCode,
                          String apiName,
                          String status,
                          String moduleCode) {

    /** 接口是否启用，停用由网关拦截并返回 423 */
    public boolean enabled() {
        return "ENABLED".equalsIgnoreCase(status);
    }

    /** 方法是否匹配，空值或 * 视为不限 */
    public boolean methodMatched(String requestMethod) {
        return method == null || method.isBlank() || "*".equals(method)
                || method.equalsIgnoreCase(requestMethod);
    }
}
