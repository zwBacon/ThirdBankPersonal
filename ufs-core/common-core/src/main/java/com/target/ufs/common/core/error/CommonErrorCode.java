package com.target.ufs.common.core.error;

import lombok.Getter;

/**
 * 通用错误码（仅 4 个，与业务错误码严格分离）。
 *
 * <p><b>不含 SUCCESS</b>：成功由 {@code Result.ok()} 的 {@code code="200"} 表达，不走 {@code errorCode}。</p>
 *
 * <p>业务服务如与这 4 个语义冲突，应自建枚举；<b>禁止</b>修改本类值。</p>
 *
 * @author ufs-core
 */
@Getter
public enum CommonErrorCode implements ErrorCode {

    /** 参数校验失败（{@code @Valid} 失败 / {@code IllegalArgumentException}）。 */
    PARAM_INVALID("P4001", "参数校验失败"),

    /** 未认证或凭证已过期（HTTP 401）。 */
    UNAUTHORIZED("P4010", "未认证或凭证已过期"),

    /** 无权限访问该操作（HTTP 403）。 */
    FORBIDDEN("P4030", "无权限访问该操作"),

    /** 系统异常兜底（HTTP 200）。 */
    SYSTEM_ERROR("P5001", "系统异常，请联系管理员"),
    ;

    private final String code;
    private final String message;

    CommonErrorCode(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
