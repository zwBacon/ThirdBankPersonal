package com.target.ydbank.gateway.support;

/**
 * 网关使用的 Redis 键契约。
 * <p>
 * 权限资源与角色授权由 config-service 维护写入，网关只读；
 * 授权变更时 config-service 递增版本号并向 {@link #PERMISSION_CHANNEL} 发布消息，
 * 网关收到消息后失效并重载本地缓存。
 *
 * <pre>
 * ydbank:auth:permission:version   String  全局权限版本号
 * ydbank:auth:permission:api       Hash    field = "METHOD 路径模式"，value = {"permCode":"","apiName":"","status":"ENABLED","moduleCode":""}
 * ydbank:auth:permission:role      Hash    field = roleCode，value = ["权限码", ...]（JSON 数组）
 * ydbank:auth:token:blacklist:{jti} String 登出令牌黑名单，TTL 等于令牌剩余有效期
 * </pre>
 */
public final class GatewayCacheKeys {

    /** 全局权限版本号 */
    public static final String PERMISSION_VERSION = "ydbank:auth:permission:version";

    /** 权限版本变更发布订阅频道，消息体为新的版本号 */
    public static final String PERMISSION_CHANNEL = "ydbank:auth:permission:channel";

    /** 接口权限资源缓存 */
    public static final String PERMISSION_API_HASH = "ydbank:auth:permission:api";

    /** 角色权限码缓存 */
    public static final String PERMISSION_ROLE_HASH = "ydbank:auth:permission:role";

    /** accessToken 黑名单键前缀，完整键为前缀 + 令牌 jti */
    public static final String TOKEN_BLACKLIST_PREFIX = "ydbank:auth:token:blacklist:";

    private GatewayCacheKeys() {
    }
}
