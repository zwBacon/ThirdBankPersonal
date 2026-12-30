package com.target.ydbank.gateway.handler;

import com.target.ydbank.gateway.support.GatewayErrorWriter;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.io.IOException;

/**
 * 网关全局异常处理：捕获过滤器链与路由过程中的异常，统一输出 {@link com.target.ydbank.iam.core.Result} 格式。
 * <p>
 * 优先级高于 Spring Boot 默认错误处理器，保证网关层错误响应体与业务服务一致。
 */
@Component
@Order(-2)
public class GatewayErrorWebExceptionHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayErrorWebExceptionHandler.class);

    private final GatewayErrorWriter errorWriter;

    public GatewayErrorWebExceptionHandler(GatewayErrorWriter errorWriter) {
        this.errorWriter = errorWriter;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }
        String path = exchange.getRequest().getPath().value();
        if (ex instanceof BizException bizException) {
            log.warn("网关业务异常 code={}, path={}, msg={}",
                    bizException.getCode(), path, bizException.getMessage());
            return errorWriter.write(exchange, statusOf(bizException.getErrorCode()),
                    bizException.getErrorCode(), bizException.getMessage());
        }
        if (ex instanceof ResponseStatusException statusException) {
            return handleStatusException(exchange, statusException, path);
        }
        if (ex instanceof IOException) {
            log.error("下游服务调用失败 path={}", path, ex);
            return errorWriter.write(exchange, HttpStatus.SERVICE_UNAVAILABLE,
                    ErrorCode.SYSTEM_ERROR, "下游服务不可用，请稍后重试");
        }
        log.error("网关未处理异常 path={}", path, ex);
        return errorWriter.write(exchange, HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.SYSTEM_ERROR, null);
    }

    private Mono<Void> handleStatusException(ServerWebExchange exchange,
                                             ResponseStatusException ex,
                                             String path) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        log.warn("网关路由异常 status={}, path={}, reason={}", status.value(), path, ex.getReason());
        return switch (status) {
            case NOT_FOUND -> errorWriter.write(exchange, HttpStatus.NOT_FOUND,
                    ErrorCode.API_NOT_FOUND, "接口不存在");
            case TOO_MANY_REQUESTS -> errorWriter.write(exchange, HttpStatus.TOO_MANY_REQUESTS,
                    ErrorCode.RATE_LIMITED, null);
            case SERVICE_UNAVAILABLE, GATEWAY_TIMEOUT -> errorWriter.write(exchange,
                    HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.SYSTEM_ERROR, "下游服务不可用，请稍后重试");
            default -> errorWriter.write(exchange, status, ErrorCode.SYSTEM_ERROR, null);
        };
    }

    private static HttpStatus statusOf(ErrorCode errorCode) {
        return switch (errorCode) {
            case UNAUTHENTICATED, TOKEN_INVALID, TOKEN_EXPIRED, SESSION_EXPIRED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN, NO_PERMISSION, MODULE_ACCESS_DENIED -> HttpStatus.FORBIDDEN;
            case API_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case API_DISABLED -> HttpStatus.LOCKED;
            case RATE_LIMITED -> HttpStatus.TOO_MANY_REQUESTS;
            case PARAM_INVALID, PARAM_MISSING, PARAM_TYPE_MISMATCH, REQUEST_BODY_INVALID -> HttpStatus.BAD_REQUEST;
            case IDEMPOTENT_CONFLICT, OPTIMISTIC_LOCK_CONFLICT -> HttpStatus.CONFLICT;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
