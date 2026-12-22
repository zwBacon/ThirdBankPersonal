package com.target.ufs.gateway.filter.log;

import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.gateway.constant.FilterOrderConstants;
import com.target.ufs.gateway.constant.GatewayConstants;
import com.target.ufs.gateway.constant.GatewayIpHeaderConstants;
import com.target.ufs.gateway.util.IpUtils;
import com.target.ufs.gateway.util.JsonUtils;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 访问日志过滤器。
 *
 * <p>职责：记录每个请求的方法、路径、用户、状态码、耗时、客户端 IP、UA、时间戳，
 * 用于网关审计埋点。不记录业务细节，不记录 Authorization / Token 等敏感信息。</p>
 *
 * <p>执行顺序：{@link FilterOrderConstants#ACCESS_LOG}（-80），
 * 位于 JwtAuthFilter（-90）之后、路由转发（NettyRoutingFilter）之前。</p>
 *
 * <p>说明：</p>
 * <ul>
 *     <li>请求开始时间写入 {@code exchange.getAttributes()}，禁止 ThreadLocal；</li>
 *     <li>userId 由 JwtAuthFilter 写入 {@link GatewayConstants#ATTR_USER_ID}，本类只读；</li>
 *     <li>日志输出通过 {@code doFinally} 在响应结束/取消/异常时统一记录；</li>
 *     <li>日志异常 try/catch 兜底，绝不影响响应流。</li>
 * </ul>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccessLogFilter implements GlobalFilter, Ordered {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern(JsonUtils.DATE_TIME_PATTERN);

    private static final String DEFAULT_VALUE = "-";

    private final Tracer tracer;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        exchange.getAttributes().put(GatewayConstants.ATTR_START_TIME, System.currentTimeMillis());

        Span span = tracer.currentSpan();
        if (span != null) {
            exchange.getAttributes().put(GatewayConstants.ATTR_TRACE_ID, span.context().traceId());
        }

        return chain.filter(exchange).doFinally(signalType -> writeAccessLog(exchange));
    }

    /**
     * 输出访问日志。所有异常均吞掉，仅 warn，不影响响应。
     *
     * @param exchange 当前请求
     */
    private void writeAccessLog(ServerWebExchange exchange) {
        try {
            long startTime = getAttributeAsLong(
                    exchange, GatewayConstants.ATTR_START_TIME, System.currentTimeMillis());
            long durationMs = System.currentTimeMillis() - startTime;

            ServerHttpRequest request = exchange.getRequest();
            ServerHttpResponse response = exchange.getResponse();

            String traceId = getAttributeAsString(exchange, GatewayConstants.ATTR_TRACE_ID);
            String userId = getAttributeAsString(exchange, GatewayConstants.ATTR_USER_ID);
            String userAgent = request.getHeaders().getFirst(GatewayIpHeaderConstants.USER_AGENT);
            HttpMethod method = request.getMethod();

            Map<String, Object> record = new LinkedHashMap<>(16);
            record.put("traceId", defaultIfBlank(traceId));
            record.put("method", method == null ? DEFAULT_VALUE : method.name());
            record.put("path", request.getURI().getPath());
            record.put("userId", defaultIfBlank(userId));
            record.put("status", resolveStatusValue(response));
            record.put("durationMs", durationMs);
            record.put("clientIp", IpUtils.getClientIp(request));
            record.put("userAgent", defaultIfBlank(userAgent));
            record.put("timestamp", LocalDateTime.now().format(TIMESTAMP_FORMATTER));

            log.info("access-log {}", JsonUtils.toJson(record));
        } catch (Exception e) {
            // 日志失败不得影响响应流
            log.warn("write access log failed", e);
        }
    }

    private int resolveStatusValue(ServerHttpResponse response) {
        HttpStatusCode statusCode = response.getStatusCode();
        return statusCode == null ? HttpStatus.OK.value() : statusCode.value();
    }

    private String getAttributeAsString(ServerWebExchange exchange, String key) {
        Object value = exchange.getAttributes().get(key);
        return value == null ? null : value.toString();
    }

    private long getAttributeAsLong(ServerWebExchange exchange, String key, long defaultValue) {
        Object value = exchange.getAttributes().get(key);
        return value instanceof Long longValue ? longValue : defaultValue;
    }

    private String defaultIfBlank(String value) {
        return value == null || value.isBlank() ? DEFAULT_VALUE : value;
    }

    @Override
    public int getOrder() {
        return FilterOrderConstants.ACCESS_LOG;
    }
}
