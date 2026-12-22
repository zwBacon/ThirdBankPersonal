package com.target.ufs.gateway.handler;

import com.target.ufs.gateway.constant.GatewayConstants;
import com.target.ufs.gateway.enums.GatewayErrorCodeEnum;
import com.target.ufs.gateway.exception.GatewayException;
import com.target.ufs.gateway.result.GatewayResult;
import com.target.ufs.gateway.util.JsonUtils;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.netty.channel.ConnectTimeoutException;
import io.netty.handler.timeout.ReadTimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;

/**
 * 网关全局异常处理器。
 *
 * <p>职责：捕获网关层所有异常并转换为统一响应
 * {@code {code:"500", success:false, errorCode:"Gxxxx", errorMessage:"...", traceId:"..."}}。</p>
 *
 * <p>执行优先级：{@code @Order(-2)}，优先于 Spring Boot 默认
 * {@code DefaultErrorWebExceptionHandler}（-1）。</p>
 *
 * @author ufs-core
 * @version 1.1.3
 */
@Slf4j
@Component
@Order(-2)
@RequiredArgsConstructor
public class GlobalExceptionHandler implements ErrorWebExceptionHandler {

    /** 序列化兜底（避免 JsonUtils 再次失败导致响应流 hang） */
    private static final String FALLBACK_BODY =
            "{\"code\":\"500\",\"success\":false,\"errorCode\":\"G9999\",\"errorMessage\":\"网关内部异常\"}";

    private final Tracer tracer;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }

        GatewayErrorCodeEnum errorCode = resolveErrorCode(ex);
        String path = exchange.getRequest().getURI().getPath();
        log.warn("gateway exception, path={}, method={}, errorCode={}, message={}",
                path,
                exchange.getRequest().getMethod(),
                errorCode.getCode(),
                ex.getMessage());

        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.valueOf(errorCode.httpStatus()));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        byte[] bytes;
        try {
            GatewayResult<Void> body = GatewayResult.error(errorCode, currentTraceId());
            bytes = JsonUtils.toJson(body).getBytes(StandardCharsets.UTF_8);
        } catch (RuntimeException serializeError) {
            log.error("serialize error response failed", serializeError);
            bytes = FALLBACK_BODY.getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    /**
     * 异常 → 错误码映射。按具体度从高到低判断，避免父类被先匹配。
     */
    private GatewayErrorCodeEnum resolveErrorCode(Throwable ex) {
        // 1. 网关业务异常：直接沿用其 errorCode
        if (ex instanceof GatewayException ge) {
            return ge.getErrorCode();
        }
        // 2. ResponseStatusException：404 / 504 有专门映射
        if (ex instanceof ResponseStatusException rse) {
            int status = rse.getStatusCode().value();
            if (status == HttpStatus.NOT_FOUND.value()) {
                return GatewayErrorCodeEnum.ROUTE_NOT_FOUND;
            }
            if (status == HttpStatus.GATEWAY_TIMEOUT.value()) {
                return GatewayErrorCodeEnum.ROUTE_TIMEOUT;
            }
            return GatewayErrorCodeEnum.SYSTEM_ERROR;
        }
        // 3. 超时（JDK / Netty）
        if (ex instanceof TimeoutException || ex instanceof ReadTimeoutException) {
            return GatewayErrorCodeEnum.ROUTE_TIMEOUT;
        }
        // 4. 连接失败（JDK / Netty / WebClient）
        if (ex instanceof ConnectException
                || ex instanceof ConnectTimeoutException
                || ex instanceof WebClientRequestException) {
            return GatewayErrorCodeEnum.SERVICE_UNAVAILABLE;
        }
        // 5. 请求体过大
        if (ex instanceof DataBufferLimitException) {
            return GatewayErrorCodeEnum.PAYLOAD_TOO_LARGE;
        }
        // 6. Reactor 把同步异常包装为 ReactiveException，解包后重新判定
        if ("reactor.core.Exceptions$ReactiveException".equals(ex.getClass().getName())
                && ex.getCause() != null) {
            return resolveErrorCode(ex.getCause());
        }
        // 7. 兜底
        return GatewayErrorCodeEnum.SYSTEM_ERROR;
    }

    /**
     * 获取当前 traceId（Span 优先，MDC 兜底）。
     */
    private String currentTraceId() {
        Span span = tracer.currentSpan();
        if (span != null) {
            return span.context().traceId();
        }
        String mdcTraceId = MDC.get(GatewayConstants.TRACE_ID_MDC_KEY);
        return (mdcTraceId == null || mdcTraceId.isBlank()) ? null : mdcTraceId;
    }
}
