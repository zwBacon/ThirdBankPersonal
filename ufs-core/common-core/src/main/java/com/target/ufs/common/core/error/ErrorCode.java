package com.target.ufs.common.core.error;

/**
 * 错误码契约（B3 新建）。
 *
 * <p>各服务自持业务错误码枚举（如产品中心 {@code ErrorCodeEnum}、网关 {@code GatewayErrorCodeEnum}）
 * 只需 {@code implements ErrorCode}，即可被 {@link com.target.ufs.common.core.result.Result#error(ErrorCode)}
 * 与 {@link com.target.ufs.common.core.exception.BizException} 消费。</p>
 *
 * <p><b>禁止</b>：本接口<b>不</b>提供默认实现、<b>不</b>内嵌任何错误码枚举值。</p>
 *
 * @author ufs-core
 */
public interface ErrorCode {

    /**
     * 错误码（如 {@code P01001} / {@code G0001}）。
     *
     * @return 错误码
     */
    String getCode();

    /**
     * 错误信息（枚举默认文案，可被调用方覆盖）。
     *
     * @return 错误信息
     */
    String getMessage();
}
