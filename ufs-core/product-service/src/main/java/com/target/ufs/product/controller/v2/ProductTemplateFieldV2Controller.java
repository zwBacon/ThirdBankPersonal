package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.response.TemplateFieldResp;
import com.target.ufs.product.entity.template.AurumProductTemplate;
import com.target.ufs.product.service.v2.ProductTemplateFieldService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * T04：产品模板属性清单（契约 §2.9）。
 */
@RestController
@RequestMapping("/v2/product-template-fields")
@RequiredArgsConstructor
public class ProductTemplateFieldV2Controller {

    private final ProductTemplateFieldService service;

    @GetMapping
    public Result<TemplateFieldResp> query(@RequestParam String productType,
                                           @RequestParam(required = false) String templateId,
                                           @RequestParam(defaultValue = "CREATE") String stage) {
        return Result.ok(service.query(productType, templateId, stage));
    }

    @GetMapping("/single-template")
    public Result<AurumProductTemplate> querySingleTemplate(@RequestParam String productType,
                                                            @RequestParam(required = true) String templateId) {
        return Result.ok(service.querySingleTemplate(productType, templateId));
    }
}
