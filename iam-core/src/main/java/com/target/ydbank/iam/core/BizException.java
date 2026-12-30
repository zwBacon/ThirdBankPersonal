package com.target.ydbank.iam.core;

/**
 * 业务异常，携带 {@link ErrorCode}，由 {@link GlobalExceptionHandler} 统一转换为 {@link Result}。
 */
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode errorCode;

    private final transient Object[] args;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMsg());
        this.errorCode = errorCode;
        this.args = null;
    }

    public BizException(ErrorCode errorCode, Object... args) {
        super(format(errorCode.getMsg(), args));
        this.errorCode = errorCode;
        this.args = args;
    }

    public BizException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMsg(), cause);
        this.errorCode = errorCode;
        this.args = null;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public int getCode() {
        return errorCode.getCode();
    }

    public Object[] getArgs() {
        return args;
    }

    private static String format(String template, Object... args) {
        if (args == null || args.length == 0) {
            return template;
        }
        return String.format(template, args);
    }
}
