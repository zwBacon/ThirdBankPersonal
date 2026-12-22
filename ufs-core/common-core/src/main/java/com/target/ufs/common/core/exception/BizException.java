package com.target.ufs.common.core.exception;

import com.target.ufs.common.core.error.ErrorCode;

/**
 * 业务异常（各服务统一抛出）。
 *
 * <p><b>构造优先级</b>：</p>
 * <ul>
 *   <li>{@link #BizException(ErrorCode, Object...)}：模板 {@code {}} 占位符从左到右替换；{@code args} 不足时保留 {@code {}} 原样</li>
 *   <li>{@link #BizException(ErrorCode)}：无占位符的错误码</li>
 *   <li>{@link #BizException(String)}：{@code @Deprecated}，仅 {@code getCode()==null}，供 {@code GlobalExceptionHandler} 兜底</li>
 * </ul>
 *
 * <p><b>占位符不用 {@code %s}</b>：避免 {@code %} 转义问题（如 "折扣 0~1" / "百分比 15%"）。</p>
 *
 * <p><b>{@code code}</b>：来自 {@link ErrorCode#getCode()}；{@code @Deprecated} 构造为 {@code null}。</p>
 *
 * @author ufs-core
 */
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务错误码（如 "P01001"）；{@code @Deprecated} 构造下为 null。 */
    private final String code;

    /**
     * 多参构造：{@link ErrorCode} + 占位符参数。
     *
     * @param errorCode 错误码枚举
     * @param args      {@code {}} 占位符参数
     */
    public BizException(ErrorCode errorCode, Object... args) {
        super(format(errorCode.getMessage(), args));
        this.code = errorCode.getCode();
    }

    /**
     * 单参构造：仅用于无占位符的错误码。
     *
     * @param errorCode 错误码枚举
     */
    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    /**
     * @param message 原始消息
     * @deprecated 请改用 {@link #BizException(ErrorCode)} 或 {@link #BizException(ErrorCode, Object...)}。
     * 此类调用 {@code getCode()} 返回 null，{@code GlobalExceptionHandler} 按系统异常兜底。
     */
    @Deprecated
    public BizException(String message) {
        super(message);
        this.code = null;
    }

    /**
     * 业务错误码。
     *
     * @return 错误码；{@code @Deprecated String} 构造下为 null
     */
    public String getCode() {
        return code;
    }

    /**
     * {@code {}} 占位符替换：从左到右依次用 args 替换，args 不足时保留 {@code {}} 原样。
     *
     * @param template 模板
     * @param args     参数
     * @return 替换后文本
     */
    private static String format(String template, Object... args) {
        if (template == null || args == null || args.length == 0) {
            return template;
        }
        StringBuilder sb = new StringBuilder(template.length() + 32);
        int argIdx = 0;
        int i = 0;
        final int len = template.length();
        while (i < len) {
            char c = template.charAt(i);
            if (c == '{' && i + 1 < len && template.charAt(i + 1) == '}') {
                if (argIdx < args.length) {
                    sb.append(args[argIdx] == null ? "null" : String.valueOf(args[argIdx]));
                    argIdx++;
                } else {
                    sb.append("{}");
                }
                i += 2;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }
}
