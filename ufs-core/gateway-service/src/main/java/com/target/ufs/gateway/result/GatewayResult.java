package com.target.ufs.gateway.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.target.ufs.gateway.constant.GatewayConstants;
import com.target.ufs.gateway.enums.GatewayErrorCodeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 网关统一响应封装。
 *
 * <p><b>三方契约（网关 / bank-common / 前端 request.ts 必须完全一致）</b>：</p>
 * <pre>
 *   字段：code / success / data / errorCode / errorMessage / traceId
 *   禁止：message（历史遗留，前端仅作可选兜底，后端不输出）
 *   禁止：任何字段为 null 时仍序列化（@JsonInclude(NON_NULL)）
 * </pre>
 *
 * <p><b>success 字段红线</b>：所有静态工厂（{@link #ok} / {@link #error}）
 * 均强制 {@code setSuccess(...)}，杜绝 {@code null}。前端
 * {@code body.success !== true} 走失败分支。</p>
 *
 * @param <T> 数据类型
 * @author ufs-core
 * @version 1.1.3
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GatewayResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 响应码："200" 成功，"500" 失败（HTTP 语义层，兼容旧前端字面量） */
    private String code;

    /** 响应布尔标识（所有工厂方法强制 set，禁止 null） */
    private Boolean success;

    /** 业务数据（成功时） */
    private T data;

    /** 错误码（仅失败时存在，前缀 G） */
    private String errorCode;

    /** 错误信息（仅失败时存在） */
    private String errorMessage;

    /** 链路追踪 ID（成功 / 失败均可回填） */
    private String traceId;

    // ==================== 成功响应 ====================

    public static <T> GatewayResult<T> ok(T data) {
        GatewayResult<T> result = new GatewayResult<>();
        result.setCode(GatewayConstants.SUCCESS_CODE);
        result.setSuccess(Boolean.TRUE);
        result.setData(data);
        return result;
    }

    public static <T> GatewayResult<T> ok(T data, String traceId) {
        GatewayResult<T> result = ok(data);
        result.setTraceId(traceId);
        return result;
    }

    public static <T> GatewayResult<T> ok() {
        return ok(null);
    }

    // ==================== 失败响应 ====================

    public static <T> GatewayResult<T> error(GatewayErrorCodeEnum errorCode) {
        return error(errorCode, errorCode.getMessage(), null);
    }

    public static <T> GatewayResult<T> error(GatewayErrorCodeEnum errorCode, String traceId) {
        return error(errorCode, errorCode.getMessage(), traceId);
    }

    public static <T> GatewayResult<T> error(GatewayErrorCodeEnum errorCode,
                                             String errorMessage,
                                             String traceId) {
        GatewayResult<T> result = new GatewayResult<>();
        result.setCode(GatewayConstants.ERROR_CODE);
        result.setSuccess(Boolean.FALSE);
        result.setErrorCode(errorCode.getCode());
        result.setErrorMessage(errorMessage == null ? errorCode.getMessage() : errorMessage);
        result.setTraceId(traceId);
        return result;
    }
}
