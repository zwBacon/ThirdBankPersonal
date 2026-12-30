package com.target.ydbank.gateway.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.Result;
import com.target.ydbank.iam.core.TraceIdUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * 网关统一错误响应输出：HTTP 状态码按《全局规约》6.2 语义返回，
 * 响应体统一为 {@link Result} 格式。
 */
@Component
public class GatewayErrorWriter {

    private static final Logger log = LoggerFactory.getLogger(GatewayErrorWriter.class);

    private final ObjectMapper objectMapper;

    public GatewayErrorWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Mono<Void> write(ServerWebExchange exchange, HttpStatus status, ErrorCode errorCode, String msg) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.empty();
        }
        Result<Void> result = Result.fail(errorCode.getCode(), StringUtils.hasText(msg) ? msg : errorCode.getMsg());
        result.setTraceId(traceId(exchange));
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(serialize(result, errorCode))));
    }

    private byte[] serialize(Result<Void> result, ErrorCode errorCode) {
        try {
            return objectMapper.writeValueAsBytes(result);
        } catch (JsonProcessingException ex) {
            log.error("统一响应体序列化失败", ex);
            String fallback = "{\"code\":" + errorCode.getCode() + ",\"msg\":\"" + errorCode.getMsg() + "\"}";
            return fallback.getBytes(StandardCharsets.UTF_8);
        }
    }

    private String traceId(ServerWebExchange exchange) {
        String traceId = exchange.getAttribute(GatewayHeaders.ATTR_TRACE_ID);
        return traceId == null ? TraceIdUtil.generate() : traceId;
    }
}
