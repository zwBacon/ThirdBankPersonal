package com.target.ufs.gateway.util;

import com.target.ufs.gateway.constant.GatewayConstants;
import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.gateway.constant.GatewayIpHeaderConstants;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;

import java.net.InetSocketAddress;

/**
 * 客户端真实 IP 解析工具（WebFlux 版本）。
 *
 * <p>职责：从 {@link ServerHttpRequest} 的代理头中解析客户端真实 IP，
 * 依次尝试 {@code X-Forwarded-For} → {@code X-Real-IP} →
 * {@code Proxy-Client-IP} → {@code WL-Proxy-Client-IP} → 远端地址。</p>
 *
 * <p>注意：本类不得使用 {@code HttpServletRequest}（Servlet 栈），
 * 网关为响应式栈，仅接受 {@link ServerHttpRequest}。</p>
 *
 * @author ufs-core
 * @version 1.0.0
 */
public final class IpUtils {

    private IpUtils() {
        throw new UnsupportedOperationException("工具类禁止实例化");
    }

    /**
     * 获取客户端真实 IP。
     *
     * @param request 当前请求
     * @return 客户端 IP，解析失败返回 {@link GatewayConstants#IP_UNKNOWN}
     */
    public static String getClientIp(ServerHttpRequest request) {
        if (request == null) {
            return GatewayConstants.IP_UNKNOWN;
        }
        HttpHeaders headers = request.getHeaders();

        String ip = resolveFromHeader(headers, GatewayIpHeaderConstants.X_FORWARDED_FOR);
        if (ip != null) {
            return ip;
        }
        ip = resolveFromHeader(headers, GatewayIpHeaderConstants.X_REAL_IP);
        if (ip != null) {
            return ip;
        }
        ip = resolveFromHeader(headers, GatewayIpHeaderConstants.PROXY_CLIENT_IP);
        if (ip != null) {
            return ip;
        }
        ip = resolveFromHeader(headers, GatewayIpHeaderConstants.WL_PROXY_CLIENT_IP);
        if (ip != null) {
            return ip;
        }

        InetSocketAddress remoteAddress = request.getRemoteAddress();
        if (remoteAddress != null && remoteAddress.getAddress() != null) {
            String hostAddress = remoteAddress.getAddress().getHostAddress();
            return GatewayConstants.LOCALHOST_IPV6.equals(hostAddress)
                    ? GatewayConstants.LOCALHOST_IPV4
                    : hostAddress;
        }
        return GatewayConstants.IP_UNKNOWN;
    }

    /**
     * 从指定 Header 解析 IP，支持多级代理（X-Forwarded-For 逗号分隔，取第一个有效值）。
     *
     * @param headers    HTTP Header
     * @param headerName Header 名称
     * @return 有效 IP；无有效值返回 {@code null}
     */
    private static String resolveFromHeader(HttpHeaders headers, String headerName) {
        String value = headers.getFirst(headerName);
        if (!isValid(value)) {
            return null;
        }
        String[] parts = value.split(GatewayConstants.FORWARDED_FOR_SEPARATOR);
        for (String part : parts) {
            String candidate = part.trim();
            if (isValid(candidate)) {
                return GatewayConstants.LOCALHOST_IPV6.equals(candidate)
                        ? GatewayConstants.LOCALHOST_IPV4
                        : candidate;
            }
        }
        return null;
    }

    /**
     * 判断 IP 字符串是否有效（非空、非 unknown）。
     *
     * @param ip IP 字符串
     * @return true 表示有效
     */
    private static boolean isValid(String ip) {
        return ip != null
                && !ip.isBlank()
                && !GatewayConstants.IP_UNKNOWN.equalsIgnoreCase(ip.trim());
    }
}
