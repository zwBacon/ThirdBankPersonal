package com.target.ufs.common.core.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.target.ufs.common.core.constant.CommonConstants;
import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.common.core.error.ErrorCode;
import lombok.Data;
import org.slf4j.MDC;

import java.io.Serializable;

/**
 * 统一响应体（三方契约唯一实现，对齐 GATEWAY_SPEC v1.1.1 附录 D / FRONTEND_SPEC v1.2.3 4.2）。
 *
 * <p><b>字段（6 个，无 message）</b>：{@code code / success / data / errorCode / errorMessage / traceId}。</p>
 *
 * <p><b>不变式</b>：成功 ⇔ {@code code="200"} ⇔ {@code success=true}；失败 ⇔ {@code code="500"} ⇔ {@code success=false}。
 * 业务码只放 {@code errorCode}，不进 {@code code}。</p>
 *
 * <p><b>success 红线</b>：所有工厂强制 set，禁止 null（前端 {@code success !== true} 判定依赖）。</p>
 *
 * <p><b>traceId</b>：自动从 {@link MDC} 读取 {@link HeaderConstants#TRACE_ID_MDC_KEY}，
 * null/blank 时输出 null（{@code @JsonInclude(NON_NULL)} 下不序列化）。</p>
 *
 * <p><b>工厂优先级</b>（新代码）：</p>
 * <ul>
 *   <li>成功：{@link #ok()} / {@link #ok(Object)}</li>
 *   <li>失败：{@link #error(ErrorCode)} / {@link #error(ErrorCode, String)} / {@link #error(String, String, String)}</li>
 *   <li>旧别名 {@link #success()} / {@link #success(Object)} 仅产品中心过渡，{@code @Deprecated}，新代码禁用</li>
 * </ul>
 *
 * @param <T> 业务数据类型
 * @author ufs-core
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** HTTP 语义层：成功 {@code "200"}；失败 {@code "500"}。业务码在 {@link #errorCode}。 */
    private String code;

    /** 业务成功判定：{@code true} / {@code false}，禁止 {@code null}（所有工厂强制 set）。 */
    private Boolean success;

    /** 业务数据（成功时）。 */
    private T data;

    /** 业务错误码（{@code P/D/M/R/G} 前缀），仅失败时存在。 */
    private String errorCode;

    /** 错误信息（唯一有效字段），仅失败时存在。 */
    private String errorMessage;

    /** 链路追踪 ID（成功 / 失败均可回填），来源 {@link MDC}。 */
    private String traceId;

    // ==================== 成功 ====================

    /**
     * 构建无数据的成功响应。
     *
     * @param <T> 数据类型
     * @return {@code code="200" success=true}
     */
    public static <T> Result<T> ok() {
        return ok(null);
    }

    /**
     * 构建带数据的成功响应。
     *
     * @param data 业务数据（可为 null）
     * @param <T>  数据类型
     * @return {@code code="200" success=true data=data}
     */
    public static <T> Result<T> ok(T data) {
        Result<T> r = new Result<>();
        r.setCode(CommonConstants.SUCCESS_CODE);
        r.setSuccess(Boolean.TRUE);              // 强制 set，禁止 null
        r.setData(data);
        r.setTraceId(currentTraceId());
        return r;
    }

    // ==================== 失败 ====================

    /**
     * 用错误码枚举构建失败响应。
     *
     * @param errorCode 错误码枚举（P/D/M/R/G 前缀）
     * @param <T>       数据类型
     * @return {@code code="500" success=false errorCode=errorCode.getCode()}
     */
    public static <T> Result<T> error(ErrorCode errorCode) {
        return error(CommonConstants.ERROR_CODE, errorCode.getCode(), errorCode.getMessage());
    }

    /**
     * 用错误码枚举 + 自定义消息构建失败响应。
     *
     * @param errorCode 错误码枚举
     * @param message   覆盖枚举默认 {@code getMessage()}
     * @param <T>       数据类型
     * @return {@code code="500" success=false errorCode=errorCode.getCode() errorMessage=message}
     */
    public static <T> Result<T> error(ErrorCode errorCode, String message) {
        return error(CommonConstants.ERROR_CODE, errorCode.getCode(), message);
    }

    /**
     * 全量工厂：显式指定 {@code code / errorCode / errorMessage}。
     * <p>主要用于网关 / GlobalExceptionHandler 等需要控制 {@code code} 的场景；
     * 业务代码推荐 {@link #error(ErrorCode)}。</p>
     *
     * @param code        HTTP 语义层 code（{@code "200"} / {@code "500"}）；null → {@code "500"}
     * @param errorCode   业务错误码
     * @param errorMessage 错误信息
     * @param <T>         数据类型
     * @return 失败响应
     */
    public static <T> Result<T> error(String code, String errorCode, String errorMessage) {
        Result<T> r = new Result<>();
        r.setCode(code == null ? CommonConstants.ERROR_CODE : code);
        r.setSuccess(Boolean.FALSE);             // 强制 set，禁止 null
        r.setErrorCode(errorCode);
        r.setErrorMessage(errorMessage);
        r.setTraceId(currentTraceId());
        return r;
    }

    // ==================== @Deprecated 别名（产品中心过渡，新代码禁用） ====================

    /**
     * @deprecated 请改用 {@link #ok()}
     * @return 无数据的成功响应
     */
    @Deprecated
    public static <T> Result<T> success() {
        return ok();
    }

    /**
     * @deprecated 请改用 {@link #ok(Object)}
     * @param data 业务数据
     * @param <T>  数据类型
     * @return 带数据的成功响应
     */
    @Deprecated
    public static <T> Result<T> success(T data) {
        return ok(data);
    }

    // ==================== 内部 ====================

    /**
     * 从 MDC 读取 traceId；null / blank 返回 null。
     *
     * @return traceId 或 null
     */
    private static String currentTraceId() {
        String traceId = MDC.get(HeaderConstants.TRACE_ID_MDC_KEY);
        return (traceId == null || traceId.isBlank()) ? null : traceId;
    }
}
