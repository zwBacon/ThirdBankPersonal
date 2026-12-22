package com.target.ufs.product.controller.rate;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.entity.rate.AurumProductRateChangeLog;
import com.target.ufs.product.service.rate.ProductRateChangeLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/rate-change-logs")
@RequiredArgsConstructor
public class ProductRateChangeLogController {

    private final ProductRateChangeLogService productRateChangeLogService;

    @GetMapping("/product/{productId}")
    public Result<List<AurumProductRateChangeLog>> listByProduct(@PathVariable Long productId) {
        return Result.ok(productRateChangeLogService.listByProduct(productId));
    }
}
