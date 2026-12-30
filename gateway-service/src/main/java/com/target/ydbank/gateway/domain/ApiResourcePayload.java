package com.target.ydbank.gateway.domain;

/**
 * Redis 接口权限资源缓存值，键为 {@code "METHOD 路径模式"}。
 */
public record ApiResourcePayload(String permCode,
                                 String apiName,
                                 String status,
                                 String moduleCode) {
}
