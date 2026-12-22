package com.target.ufs.product.controller.rate;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.dto.request.rate.ProductRateSaveRequest;
import com.target.ufs.product.dto.request.rate.RateSimulateRequest;
import com.target.ufs.product.dto.response.rate.ProductRateDetailVO;
import com.target.ufs.product.dto.response.rate.RateSimulateResultVO;
import com.target.ufs.product.service.rate.ProductRateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/product-rates")
@RequiredArgsConstructor
public class ProductRateController {

    private final ProductRateService productRateService;
    private final UserContext userContext;

    @GetMapping("/{productId}")
    public Result<ProductRateDetailVO> getByProduct(@PathVariable Long productId) {
        return Result.ok(productRateService.getByProduct(productId));
    }

    @PostMapping
    public Result<Boolean> save(@Valid @RequestBody ProductRateSaveRequest request) {
        productRateService.saveRateConfig(request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{productId}/simulate")
    public Result<RateSimulateResultVO> simulate(@PathVariable Long productId,
                                                 @RequestBody RateSimulateRequest request) {
        return Result.ok(productRateService.simulate(productId, request));
    }
}
