package com.target.ufs.iam.common;

import com.target.ufs.common.core.error.ErrorCode;

/**
 * 配置中心业务错误码（P 前缀，仅出现在 errorCode 字段）。
 */
public enum CfgErrorCode implements ErrorCode {

    UNAUTHORIZED("P4010", "登录已失效，请重新登录"),
    FORBIDDEN("P4030", "无权限访问该资源"),
    PARAM_INVALID("P4001", "参数校验失败"),
    NOT_FOUND("P4041", "数据不存在"),
    DUPLICATE("P4091", "数据已存在"),
    STATUS_INVALID("P4002", "状态不合法，无法执行该操作"),
    LOGIN_FAILED("P4011", "用户名或密码错误"),
    USER_DISABLED("P4012", "账号已被停用"),
    NOT_SUPPORTED("P4003", "暂不支持该操作"),
    RULE("P4004", "{}"),
    SYSTEM_ERROR("P5001", "系统异常，请稍后重试");

    private final String code;
    private final String message;

    CfgErrorCode(String code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
