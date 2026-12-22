package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.request.FieldRuleQueryRequest;
import com.target.ufs.product.dto.v2.response.FieldRuleResp;
import com.target.ufs.product.service.v2.ProductFieldRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * T03：产品字段规则（契约 §2.6）。
 *
 * <p>{@code POST /v2/product-field-rules}，按产品类型返回字段规则与字典选项。</p>
 */
@RestController
@RequestMapping("/v2/product-field-rules")
@RequiredArgsConstructor
public class ProductFieldRuleV2Controller {

    private final ProductFieldRuleService fieldRuleService;

    @PostMapping
    public Result<FieldRuleResp> query(@Valid @RequestBody FieldRuleQueryRequest request) {
        return Result.ok(fieldRuleService.query(request));
    }
}
