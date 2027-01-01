package com.target.ydbank.config.config;

import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.ModuleContext;
import com.target.ydbank.iam.core.TraceIdUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * 请求上下文过滤器：透传网关生成的 traceId，绑定当前登录用户与模块上下文。
 * <p>
 * 依据《全局规约》6.6、《安全与认证》7.8：用户身份与模块上下文只取网关签发的
 * {@code X-User-Id}、{@code X-Super-Admin}、{@code X-Module-Code}。
 */
@Component("configRequestContextFilter")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestContextFilter extends OncePerRequestFilter {

    /** 网关签发的用户 ID 请求头 */
    public static final String USER_ID_HEADER = "X-User-Id";

    /** 网关签发的超级管理员标记请求头 */
    public static final String SUPER_ADMIN_HEADER = "X-Super-Admin";

    /** 网关签发的可管理模块范围请求头，逗号分隔 */
    public static final String MODULE_SCOPES_HEADER = "X-Module-Scopes";

    /** 网关签发的模块编码请求头 */
    public static final String MODULE_CODE_HEADER = "X-Module-Code";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        TraceIdUtil.init(request.getHeader(TraceIdUtil.TRACE_ID_HEADER));
        UserContextHolder.set(parseUserId(request.getHeader(USER_ID_HEADER)));
        UserContextHolder.setSuperAdmin(parseSuperAdmin(request.getHeader(SUPER_ADMIN_HEADER)));
        UserContextHolder.setModuleScopes(parseModuleScopes(request.getHeader(MODULE_SCOPES_HEADER)));
        ModuleContext.set(request.getHeader(MODULE_CODE_HEADER));
        try {
            filterChain.doFilter(request, response);
        } finally {
            UserContextHolder.clear();
            ModuleContext.clear();
            TraceIdUtil.clear();
        }
    }

    private static List<String> parseModuleScopes(String value) {
        if (!StringUtils.hasText(value)) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    private static Long parseUserId(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static boolean parseSuperAdmin(String value) {
        return StringUtils.hasText(value) && ("1".equals(value.trim()) || Boolean.parseBoolean(value.trim()));
    }
}
