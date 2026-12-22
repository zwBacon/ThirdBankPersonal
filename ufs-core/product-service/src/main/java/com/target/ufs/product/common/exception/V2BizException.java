package com.target.ufs.product.common.exception;

import com.target.ufs.common.core.error.ErrorCode;
import lombok.Getter;

/**
 * /v2 业务异常：带 {@code data}，用于承载 guardErrors / 最新 version / fieldErrors。
 *
 * <p>只由 {@code controller.v2} 抛给 {@link com.target.ufs.product.config.v2.V2ExceptionHandler}。</p>
 */
@Getter
public class V2BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ErrorCode errorCode;
    private final transient Object data;

    public V2BizException(ErrorCode errorCode) {
        this(errorCode, errorCode.getMessage(), null);
    }

    public V2BizException(ErrorCode errorCode, Object data) {
        this(errorCode, errorCode.getMessage(), data);
    }

    public V2BizException(ErrorCode errorCode, String message, Object data) {
        super(message);
        this.errorCode = errorCode;
        this.data = data;
    }
}
