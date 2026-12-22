package com.target.ufs.common.infra.web;

import com.target.ufs.common.core.constant.CommonConstants;
import com.target.ufs.common.core.error.CommonErrorCode;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理（S4 starter 统一实现）。
 *
 * <p><b>异常映射（与 PRODUCT_BACKEND 3.7 一致）</b>：</p>
 * <ul>
 *   <li>{@link BizException} → 透传 {@code getCode()}，null 兜底 {@code P5001}（{@code log.warn}）</li>
 *   <li>{@link MethodArgumentNotValidException} → {@code P4001}</li>
 *   <li>{@link IllegalArgumentException} → {@code P4001}</li>
 *   <li>{@link Exception} → {@code P5001}（{@code log.error}）</li>
 * </ul>
 *
 * <p><b>装配方式</b>：由 {@code CommonInfrastructureAutoConfiguration.WebConfiguration}
 * 通过 {@code @Bean} 创建（不标 {@code @Component}，D5）；业务服务可通过自建同名 Bean 覆盖。</p>
 *
 * @author ufs-core
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 业务异常处理：透传错误码，null 走系统兜底。
     *
     * @param e 业务异常
     * @return 失败响应（{@code code="500"}）
     */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBusiness(BizException e) {
        String errorCode = e.getCode() == null
                ? CommonErrorCode.SYSTEM_ERROR.getCode()
                : e.getCode();
        log.warn("业务异常 errorCode={} message={}", errorCode, e.getMessage());
        return Result.error(CommonConstants.ERROR_CODE, errorCode, e.getMessage());
    }

    /**
     * 参数校验失败。
     *
     * @param e 校验异常
     * @return 失败响应（{@code errorCode="P4001"}）
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValid(MethodArgumentNotValidException e) {
        FieldError fieldError = e.getBindingResult().getFieldError();
        String msg = fieldError == null ? "参数校验失败" : fieldError.getDefaultMessage();
        return Result.error(CommonErrorCode.PARAM_INVALID, msg);
    }

    /**
     * 非法参数。
     *
     * @param e 参数异常
     * @return 失败响应（{@code errorCode="P4001"}）
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgument(IllegalArgumentException e) {
        return Result.error(CommonErrorCode.PARAM_INVALID, e.getMessage());
    }

    /**
     * 系统异常兜底。
     *
     * @param e 任意异常
     * @return 失败响应（{@code errorCode="P5001"}）
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.error(CommonErrorCode.SYSTEM_ERROR);
    }
}
