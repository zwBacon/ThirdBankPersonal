package com.target.ufs.gateway.exception;

import com.target.ufs.gateway.enums.GatewayErrorCodeEnum;
import lombok.Getter;

/**
 * 网关业务异常。
 *
 * <p>职责：承载 {@link GatewayErrorCodeEnum}，用于非过滤器场景（配置解析、工具类等）
 * 的统一异常表达。</p>
 *
 * <p>🔴 红线：禁止在 {@code GlobalFilter#filter} 中直接 throw 本异常。
 * 响应式栈下抛异常会导致响应流 hang，过滤器内必须使用
 * {@code Mono.error(...)} 或写入响应后返回 {@code Mono.empty()}。</p>
 *
 * <p>允许抛出的场景：</p>
 * <ul>
 *     <li>{@code @PostConstruct} 初始化阶段的配置校验；</li>
 *     <li>工具类（如 {@code JsonUtils}）的序列化失败；</li>
 *     <li>Spring Boot 启动阶段，由 {@code GlobalExceptionHandler} 兜底捕获。</li>
 * </ul>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Getter
public class GatewayException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 网关错误码枚举 */
    private final GatewayErrorCodeEnum errorCode;

    public GatewayException(GatewayErrorCodeEnum errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public GatewayException(GatewayErrorCodeEnum errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
    }

    public GatewayException(GatewayErrorCodeEnum errorCode, String detailMessage) {
        super(detailMessage);
        this.errorCode = errorCode;
    }

    public GatewayException(GatewayErrorCodeEnum errorCode, String detailMessage, Throwable cause) {
        super(detailMessage, cause);
        this.errorCode = errorCode;
    }
}
