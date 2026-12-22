package com.target.ufs.product.config.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.exception.V2BizException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * /v2 专用异常出口：把 {@link V2BizException#getData()} 写回 {@code Result.data}。
 *
 * <p>仅作用于 {@code controller.v2}，旧接口仍由全局异常处理器兜底，行为不变。</p>
 */
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.target.ufs.product.controller.v2")
public class V2ExceptionHandler {

    @ExceptionHandler(V2BizException.class)
    public Result<Object> handle(V2BizException e) {
        if (log.isDebugEnabled()) {
            log.debug("v2 业务异常 code={} msg={}", e.getErrorCode().getCode(), e.getMessage());
        }
        Result<Object> r = Result.error(e.getErrorCode(), e.getMessage());
        r.setData(e.getData());
        return r;
    }
}
