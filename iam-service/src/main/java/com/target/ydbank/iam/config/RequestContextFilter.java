package com.target.ydbank.iam.config;

import com.target.ydbank.iam.core.TraceIdUtil;
import com.target.ydbank.iam.support.RequestContext;
import com.target.ydbank.iam.support.UserContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 请求上下文过滤器：透传网关生成的 traceId，并绑定当前登录用户供审计字段填充使用。
 * <p>
 * 用户身份只取网关签发的 {@code X-User-Id}，禁止信任前端传入的 userId。
 */
@Component("iamRequestContextFilter")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        TraceIdUtil.init(request.getHeader(TraceIdUtil.TRACE_ID_HEADER));
        UserContextHolder.set(RequestContext.currentUserIdOrNull(request));
        try {
            filterChain.doFilter(request, response);
        } finally {
            UserContextHolder.clear();
            TraceIdUtil.clear();
        }
    }
}
