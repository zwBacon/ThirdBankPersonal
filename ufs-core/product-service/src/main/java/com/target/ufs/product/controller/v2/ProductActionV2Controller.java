package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.dto.v2.request.ProductActionRequest;
import com.target.ufs.product.service.v2.action.ActionExecutor;
import com.target.ufs.product.service.v2.action.ActionRequest;
import com.target.ufs.product.service.v2.action.ActionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * T13：统一动作入口（契约 §2.4）。
 *
 * <p>{@code POST /v2/products/{id}/actions/{actionCode}}，22 个动作共用；
 * SAVE_DRAFT 不在此列（走旧 {@code POST/PUT /products}）。</p>
 */
@RestController
@RequestMapping("/v2/products")
@RequiredArgsConstructor
public class ProductActionV2Controller {

    private final ActionExecutor actionExecutor;

    @PostMapping("/{id}/actions/{actionCode}")
    public Result<ActionResponse> execute(@PathVariable String id,
                                          @PathVariable String actionCode,
                                          @RequestBody(required = false) ProductActionRequest body) {
        ProductActionCodeEnum action = ProductActionCodeEnum.of(actionCode);
        if (action == null) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    Map.of("fieldErrors", List.of(
                            Map.of("fieldCode", "actionCode", "code", "UNKNOWN"))));
        }
        ProductActionRequest req = body == null ? new ProductActionRequest() : body;
        ActionRequest request = ActionRequest.builder()
                .productId(id)
                .expectedVersion(req.getExpectedVersion())
                .idempotencyKey(req.getIdempotencyKey())
                .params(req.getParams() == null ? Map.of() : req.getParams())
                .reason(req.getReason())
                .operatorContext(req.getOperatorContext())
                .build();
        return Result.ok(actionExecutor.execute(action, request));
    }
}
