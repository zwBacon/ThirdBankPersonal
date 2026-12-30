package com.target.ydbank.gateway.filter;

import com.target.ydbank.gateway.domain.UserContext;
import com.target.ydbank.gateway.entity.GwAccessLog;
import com.target.ydbank.gateway.service.AccessLogService;
import com.target.ydbank.gateway.support.GatewayHeaders;
import com.target.ydbank.iam.core.TraceIdUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 过滤器链第 6 环：访问日志。
 * <p>
 * 位于链路最外层以统计完整耗时；请求进入时缓存请求体（限长），
 * 链路结束后异步写入 gateway 自身数据库 ydbank_gateway.gw_access_log。
 */
@Component
public class AccessLogFilter implements GlobalFilter, Ordered {

    /** 过滤器链顺序：访问日志位于最外层 */
    public static final int ORDER = -1000;

    private static final Logger log = LoggerFactory.getLogger(AccessLogFilter.class);

    /** 请求体记录上限，超出截断，避免大报文占用内存 */
    private static final int MAX_BODY_BYTES = 4096;

    private static final int MAX_PATH_LENGTH = 512;

    private static final int MAX_IP_LENGTH = 64;

    private static final int MAX_USER_AGENT_LENGTH = 512;

    /** 请求体敏感字段，记录前脱敏 */
    private static final Pattern SENSITIVE_JSON = Pattern.compile(
            "(\"(?:password|oldPassword|newPassword|confirmPassword|pwd|accessToken|refreshToken|secret)\"\\s*:\\s*)\"[^\"]*\"",
            Pattern.CASE_INSENSITIVE);

    /** 查询参数敏感字段，记录前脱敏 */
    private static final Pattern SENSITIVE_QUERY = Pattern.compile(
            "(?i)(password|oldPassword|newPassword|pwd|accessToken|refreshToken|token|secret)=([^&]*)");

    private final AccessLogService accessLogService;

    public AccessLogFilter(AccessLogService accessLogService) {
        this.accessLogService = accessLogService;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startAt = System.currentTimeMillis();
        RequestBodyCapture capture = RequestBodyCapture.of(exchange.getRequest());
        ServerWebExchange target = capture == null
                ? exchange
                : exchange.mutate().request(capture.decorate(exchange.getRequest())).build();
        return chain.filter(target).doFinally(signal -> record(target, capture, startAt));
    }

    private void record(ServerWebExchange exchange, RequestBodyCapture capture, long startAt) {
        try {
            ServerHttpRequest request = exchange.getRequest();
            UserContext context = exchange.getAttribute(GatewayHeaders.ATTR_USER_CONTEXT);
            String traceId = exchange.getAttribute(GatewayHeaders.ATTR_TRACE_ID);

            GwAccessLog accessLog = new GwAccessLog();
            accessLog.setTraceId(StringUtils.hasText(traceId) ? traceId : TraceIdUtil.generate());
            accessLog.setModuleCode(exchange.getAttribute(GatewayHeaders.ATTR_MODULE_CODE));
            accessLog.setRequestPath(truncate(request.getPath().value(), MAX_PATH_LENGTH));
            accessLog.setRequestMethod(request.getMethod().name());
            accessLog.setQueryParams(maskQuery(request.getURI().getRawQuery()));
            accessLog.setRequestParams(capture == null ? null : maskBody(capture.body()));
            accessLog.setClientIp(resolveClientIp(request));
            accessLog.setUserId(context == null ? null : context.userId());
            accessLog.setUsername(context == null ? null : context.username());
            accessLog.setCostMs(System.currentTimeMillis() - startAt);
            HttpStatusCode statusCode = exchange.getResponse().getStatusCode();
            accessLog.setResponseCode(statusCode == null ? 0 : statusCode.value());
            accessLog.setAccessTime(LocalDateTime.now());
            accessLog.setUserAgent(truncate(request.getHeaders().getFirst(HttpHeaders.USER_AGENT),
                    MAX_USER_AGENT_LENGTH));
            accessLogService.save(accessLog);
        } catch (Exception ex) {
            log.warn("访问日志采集失败", ex);
        }
    }

    private static String resolveClientIp(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            String first = forwarded.split(",")[0].trim();
            if (StringUtils.hasText(first) && !"unknown".equalsIgnoreCase(first)) {
                return truncate(first, MAX_IP_LENGTH);
            }
        }
        String realIp = request.getHeaders().getFirst("X-Real-IP");
        if (StringUtils.hasText(realIp)) {
            return truncate(realIp.trim(), MAX_IP_LENGTH);
        }
        return request.getRemoteAddress() == null
                ? null
                : truncate(request.getRemoteAddress().getAddress().getHostAddress(), MAX_IP_LENGTH);
    }

    private static String maskQuery(String rawQuery) {
        if (!StringUtils.hasText(rawQuery)) {
            return null;
        }
        Matcher matcher = SENSITIVE_QUERY.matcher(rawQuery);
        return matcher.replaceAll("$1=***");
    }

    private static String maskBody(String body) {
        if (!StringUtils.hasText(body)) {
            return null;
        }
        return SENSITIVE_JSON.matcher(body).replaceAll("$1\"***\"");
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    /**
     * 请求体缓存装饰器：边转发边缓存 JSON / 表单报文，不影响下游读取。
     */
    private static final class RequestBodyCapture {

        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        private final int maxBytes;

        private RequestBodyCapture(int maxBytes) {
            this.maxBytes = maxBytes;
        }

        static RequestBodyCapture of(ServerHttpRequest request) {
            MediaType contentType = request.getHeaders().getContentType();
            if (contentType == null) {
                return null;
            }
            String type = contentType.toString().toLowerCase(Locale.ROOT);
            if (!type.contains("application/json") && !type.contains("x-www-form-urlencoded")) {
                return null;
            }
            return new RequestBodyCapture(MAX_BODY_BYTES);
        }

        ServerHttpRequest decorate(ServerHttpRequest request) {
            return new ServerHttpRequestDecorator(request) {
                @Override
                public Flux<DataBuffer> getBody() {
                    return super.getBody().doOnNext(this::collect);
                }

                private void collect(DataBuffer dataBuffer) {
                    RequestBodyCapture.this.collect(dataBuffer);
                }
            };
        }

        private void collect(DataBuffer dataBuffer) {
            synchronized (this) {
                int remaining = maxBytes - buffer.size();
                int readable = dataBuffer.readableByteCount();
                if (remaining <= 0 || readable <= 0) {
                    return;
                }
                int length = Math.min(readable, remaining);
                ByteBuffer byteBuffer = dataBuffer.asByteBuffer(dataBuffer.readPosition(), length);
                byte[] bytes = new byte[length];
                byteBuffer.get(bytes);
                buffer.write(bytes, 0, length);
            }
        }

        String body() {
            synchronized (this) {
                return buffer.size() == 0 ? null : buffer.toString(StandardCharsets.UTF_8);
            }
        }
    }
}
