package com.target.ydbank.iam.support;

/**
 * iam-service 使用的 Redis 键契约。
 *
 * <pre>
 * ydbank:iam:captcha:{captchaKey}         String  图形验证码，TTL 5 分钟，校验后立即删除
 * ydbank:iam:login:fail:{username}        String  连续登录失败计数，TTL 15 分钟
 * ydbank:iam:login:lock:{username}        String  账号锁定标记，TTL 15 分钟
 * ydbank:iam:refresh:{refreshToken}       String  refreshToken 会话记录，TTL 7 天
 * ydbank:auth:token:blacklist:{jti}       String  登出令牌黑名单，TTL 等于令牌剩余有效期
 * </pre>
 *
 * 黑名单键前缀与 gateway-service 的 GatewayCacheKeys 保持一致，网关据此拦截已登出令牌。
 */
public final class IamCacheKeys {

    /** 图形验证码 */
    public static final String CAPTCHA_PREFIX = "ydbank:iam:captcha:";

    /** 连续登录失败计数 */
    public static final String LOGIN_FAIL_PREFIX = "ydbank:iam:login:fail:";

    /** 账号锁定标记 */
    public static final String LOGIN_LOCK_PREFIX = "ydbank:iam:login:lock:";

    /** refreshToken 会话记录 */
    public static final String REFRESH_TOKEN_PREFIX = "ydbank:iam:refresh:";

    /** accessToken 黑名单键前缀，完整键为前缀 + 令牌 jti，与网关共用 */
    public static final String TOKEN_BLACKLIST_PREFIX = "ydbank:auth:token:blacklist:";

    private IamCacheKeys() {
    }
}
