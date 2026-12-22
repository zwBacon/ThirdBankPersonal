package com.target.ufs.gateway.enums;

import com.target.ufs.common.core.error.ErrorCode;
import lombok.Getter;

/**
 * 网关错误码枚举（实现 common-core {@link ErrorCode} 契约）。
 *
 * <p>职责：统一网关层错误码，禁止在代码中硬编码错误码字符串。</p>
 *
 * <p><b>编码规范（对齐 FRONTEND_SPEC 4.5.2）</b>：</p>
 * <table border="1">
 *     <tr><th>错误码</th><th>含义</th><th>HTTP status</th></tr>
 *     <tr><td>G0001</td><td>路由不存在（路径未匹配）</td><td>200</td></tr>
 *     <tr><td>G0002</td><td>下游服务不可用（熔断 / 无实例 / 连接失败）</td><td>200</td></tr>
 *     <tr><td>G0003</td><td>网关超时</td><td>200</td></tr>
 *     <tr><td>G0004</td><td>请求体过大</td><td>200</td></tr>
 *     <tr><td>G0005</td><td>限流拒绝</td><td>200</td></tr>
 *     <tr><td>G4010</td><td>网关鉴权失败（token 缺失 / 无效 / 过期）</td><td><b>401</b></td></tr>
 *     <tr><td>G4030</td><td>网关无权限（角色 / 权限码不匹配）</td><td><b>403</b></td></tr>
 *     <tr><td>G9999</td><td>网关内部异常</td><td>200</td></tr>
 * </table>
 *
 * <p><b>值不动</b>：S2 迁移只加 {@code implements ErrorCode}，枚举值与 HTTP status 语义保持不变。</p>
 *
 * @author ufs-core
 * @version 1.0.1
 */
@Getter
public enum GatewayErrorCodeEnum implements ErrorCode {

    /** 路由不存在（路径未匹配任何 Predicate） */
    ROUTE_NOT_FOUND("G0001", "请求路径不存在"),

    /** 下游服务不可用（熔断打开 / 无实例 / 连接失败） */
    SERVICE_UNAVAILABLE("G0002", "下游服务暂时不可用，请稍后重试"),

    /** 网关超时（响应超时 / 读超时） */
    ROUTE_TIMEOUT("G0003", "下游服务响应超时"),

    /** 请求体过大（超过 spring.codec.max-in-memory-size） */
    PAYLOAD_TOO_LARGE("G0004", "请求体过大"),

    /** 限流拒绝（令牌桶耗尽） */
    RATE_LIMIT_EXCEEDED("G0005", "请求过于频繁，请稍后再试"),

    /** 网关鉴权失败（token 缺失 / 无效 / 过期） */
    UNAUTHORIZED("G4010", "Token 无效或已过期"),

    /** 网关无权限（角色 / 权限码不匹配） */
    FORBIDDEN("G4030", "无访问权限"),

    /** 网关内部异常（兜底） */
    SYSTEM_ERROR("G9999", "网关内部异常"),
    ;

    /** 错误码 */
    private final String code;

    /** 错误信息 */
    private final String message;

    GatewayErrorCodeEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 是否应返回非 200 的 HTTP 状态码。
     *
     * <p>仅鉴权（401）与无权限（403）需要业务层返回非 200；
     * 其余网关错误（路由 / 熔断 / 超时 / 限流）统一 HTTP 200 + body 错误码，
     * 与产品中心一致，避免前端把网络层错误当成 HTTP 层错误处理。</p>
     *
     * @return true 表示需返回 401/403
     */
    public boolean requiresHttpErrorStatus() {
        return this == UNAUTHORIZED || this == FORBIDDEN;
    }

    /**
     * 获取对应的 HTTP 状态码数值。
     *
     * @return 401 / 403 / 200
     */
    public int httpStatus() {
        return switch (this) {
            case UNAUTHORIZED -> 401;
            case FORBIDDEN -> 403;
            default -> 200;
        };
    }
}
