package com.target.ufs.gateway.handler;

import com.target.ufs.gateway.constant.GatewayConstants;
import com.target.ufs.gateway.enums.GatewayErrorCodeEnum;
import com.target.ufs.gateway.result.GatewayResult;
import com.target.ufs.gateway.util.JsonUtils;
import org.slf4j.MDC;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * 网关统一响应写入工具。
 *
 * <p>职责：将 {@link GatewayResult} 写入 {@link ServerHttpResponse}，
 * 供过滤器 / 降级处理器 / 全局异常处理器复用。</p>
 *
 * <p><b>HTTP status 约定</b>：{@code G4010 → 401}、{@code G4030 → 403}，
 * 其余网关错误 → HTTP 200。</p>
 *
 * @author ufs-core
 * @version 1.1.3
 */
public final class GatewayResultWriter {

    private GatewayResultWriter() {
        throw new UnsupportedOperationException("工具类禁止实例化");
    }

    /**
     * 写错误响应（HTTP status 由错误码决定）。
     */
    public static Mono<Void> write(ServerWebExchange exchange, GatewayErrorCodeEnum errorCode) {
        return write(exchange, errorCode, errorCode.getMessage());
    }

    /**
     * 写错误响应（自定义错误信息，HTTP status 由错误码决定）。
     */
    public static Mono<Void> write(ServerWebExchange exchange,
                                   GatewayErrorCodeEnum errorCode,
                                   String errorMessage) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.empty();
        }
        response.setStatusCode(HttpStatus.valueOf(errorCode.httpStatus()));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        GatewayResult<Void> body = GatewayResult.error(errorCode, errorMessage, currentTraceId());
        byte[] bytes = JsonUtils.toJson(body).getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    /**
     * 从 MDC 读取当前 traceId。
     */
    private static String currentTraceId() {
        String traceId = MDC.get(GatewayConstants.TRACE_ID_MDC_KEY);
        return (traceId == null || traceId.isBlank()) ? null : traceId;
    }
}
