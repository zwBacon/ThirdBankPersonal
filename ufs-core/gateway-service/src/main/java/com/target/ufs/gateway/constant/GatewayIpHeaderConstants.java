package com.target.ufs.gateway.constant;

/**
 * 网关 IP / UA 相关 Header 常量（S2 从已删除的 {@code GatewayHeaderConstants} 迁出）。
 *
 * <p><b>为什么不迁 common-core</b>：core {@code HeaderConstants} 只收网关透传的 5 个头
 * （{@code Authorization} + 4 个 {@code X-*}）；IP / UA 头是网关自身 {@code IpUtils} /
 * {@code AccessLogFilter} 的本地读取需求，不进契约层。</p>
 *
 * <p>值与原 {@code GatewayHeaderConstants} 完全一致，不改变行为。</p>
 *
 * @author ufs-core
 */
public final class GatewayIpHeaderConstants {

    private GatewayIpHeaderConstants() {
        throw new UnsupportedOperationException("常量类禁止实例化");
    }

    /** 客户端真实 IP（标准代理头）。 */
    public static final String X_FORWARDED_FOR = "X-Forwarded-For";

    /** 客户端真实 IP（Nginx 常用）。 */
    public static final String X_REAL_IP = "X-Real-IP";

    /** 客户端真实 IP（Apache 代理）。 */
    public static final String PROXY_CLIENT_IP = "Proxy-Client-IP";

    /** 客户端真实 IP（WebLogic 代理）。 */
    public static final String WL_PROXY_CLIENT_IP = "WL-Proxy-Client-IP";

    /** 客户端 UA。 */
    public static final String USER_AGENT = "User-Agent";
}
