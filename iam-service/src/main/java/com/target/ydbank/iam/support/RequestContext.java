package com.target.ydbank.iam.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * 请求上下文解析：当前用户、accessToken、来源 IP 与设备类型。
 * <p>
 * 用户身份只认网关签发的 {@link IamHeaders#USER_ID}，缺失即视为未认证。
 */
public final class RequestContext {

    private static final String BEARER_PREFIX = "Bearer ";

    private static final int IP_MAX_LENGTH = 64;

    private static final int USER_AGENT_MAX_LENGTH = 512;

    private RequestContext() {
    }

    /**
     * 解析网关签发的当前用户，缺失时按未认证处理。
     */
    public static CurrentUser currentUser(HttpServletRequest request) {
        Long userId = currentUserIdOrNull(request);
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHENTICATED);
        }
        String roleCode = trimToNull(request.getHeader(IamHeaders.ROLE_CODE));
        boolean superAdmin = "1".equals(request.getHeader(IamHeaders.SUPER_ADMIN));
        return new CurrentUser(userId, roleCode, superAdmin);
    }

    /**
     * 解析网关上下文中的用户 ID，供审计字段填充使用，缺失时返回 null。
     */
    public static Long currentUserIdOrNull(HttpServletRequest request) {
        return parseLong(request.getHeader(IamHeaders.USER_ID));
    }

    /**
     * 提取 accessToken：优先 Authorization: Bearer，其次 accessToken 请求头。
     */
    public static String accessToken(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(authorization)
                && authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            String token = authorization.substring(BEARER_PREFIX.length()).trim();
            if (StringUtils.hasText(token)) {
                return token;
            }
        }
        return trimToNull(request.getHeader(IamHeaders.ACCESS_TOKEN));
    }

    /**
     * 解析请求来源信息，字段长度按表结构截断。
     */
    public static RequestInfo requestInfo(HttpServletRequest request, String deviceType) {
        String ip = firstForwardedFor(request.getHeader("X-Forwarded-For"));
        if (ip == null) {
            ip = trimToNull(request.getHeader("X-Real-IP"));
        }
        if (ip == null) {
            ip = request.getRemoteAddr();
        }
        return new RequestInfo(Texts.truncate(ip, IP_MAX_LENGTH),
                Texts.truncate(request.getHeader(HttpHeaders.USER_AGENT), USER_AGENT_MAX_LENGTH),
                normalizeDeviceType(deviceType));
    }

    public static String normalizeDeviceType(String deviceType) {
        if (!StringUtils.hasText(deviceType)) {
            return "WEB";
        }
        String normalized = deviceType.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "WEB", "APP", "OTHER" -> normalized;
            default -> "OTHER";
        };
    }

    private static String firstForwardedFor(String header) {
        if (!StringUtils.hasText(header)) {
            return null;
        }
        String first = header.split(",")[0].trim();
        return StringUtils.hasText(first) ? first : null;
    }

    private static Long parseLong(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
