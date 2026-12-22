package com.target.ufs.common.infra.web;

import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.common.core.util.TraceIdUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * TraceId 过滤器（S4 starter 统一实现）。
 *
 * <p>请求头 {@code X-Trace-Id} 缺失时生成 UUID 无横线；写入 MDC；回写响应头；请求结束清除。</p>
 *
 * <p><b>顺序</b>：{@link Ordered#HIGHEST_PRECEDENCE}（先于业务过滤器链）。</p>
 *
 * <p><b>装配方式</b>：由 {@code CommonInfrastructureAutoConfiguration.WebConfiguration}
 * 通过 {@code @Bean} 创建；业务服务可通过自建同名 Bean 覆盖。</p>
 *
 * @author ufs-core
 */
public class TraceIdFilter extends OncePerRequestFilter implements Ordered {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String traceId = request.getHeader(HeaderConstants.X_TRACE_ID);
        if (traceId == null || traceId.isBlank()) {
            traceId = TraceIdUtils.generate();
        }
        TraceIdUtils.setTraceId(traceId);
        response.setHeader(HeaderConstants.X_TRACE_ID, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            TraceIdUtils.clear();
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
