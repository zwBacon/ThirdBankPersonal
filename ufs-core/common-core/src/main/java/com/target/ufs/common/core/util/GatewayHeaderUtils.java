package com.target.ufs.common.core.util;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 网关透传 Header 解码工具（C12，对齐 GATEWAY_SPEC v1.1.1 5.5.1 参考实现）。
 *
 * <p>业务代码读取 {@code X-User-Name} 时必须经 {@link #decodeUserName(String)}，
 * 禁止直接使用 {@code request.getHeader("X-User-Name")} 原值——否则中文会得到
 * {@code %E5%BC%A0%E4%B8%89} 这样的编码串。</p>
 *
 * <p><b>零 Spring 依赖</b>：本类不使用 {@code StringUtils}，改用 {@code null / isBlank} 判断。</p>
 *
 * @author ufs-core
 */
public final class GatewayHeaderUtils {

    private GatewayHeaderUtils() {
        throw new UnsupportedOperationException("工具类禁止实例化");
    }

    /**
     * 解码 {@code X-User-Name}（网关 UTF-8 URL 编码）。
     *
     * @param raw 原始 header 值（可能为 null / blank / 已解码过的串）
     * @return 解码后的明文；null / blank 返回 null；非法编码返回原值
     */
    public static String decodeUserName(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return URLDecoder.decode(raw, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            // 非法 %XX 编码：原值返回，避免抛异常污染请求链
            return raw;
        }
    }

    /**
     * 解析 {@code X-User-Role}（逗号分隔）为角色列表。
     *
     * @param raw 原始 header 值（如 {@code "ADMIN,USER"}）
     * @return 去空白、去空的不可变列表；null / blank 返回空列表
     */
    public static List<String> parseRoles(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
