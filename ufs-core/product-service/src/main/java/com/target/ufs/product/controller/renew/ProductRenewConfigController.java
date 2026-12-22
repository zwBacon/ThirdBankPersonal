package com.target.ufs.product.controller.renew;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.dto.request.renew.RenewConfigSaveRequest;
import com.target.ufs.product.entity.renew.AurumProductRenewConfig;
import com.target.ufs.product.service.renew.ProductRenewConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/product-renew-configs")
@RequiredArgsConstructor
public class ProductRenewConfigController {

    private final ProductRenewConfigService productRenewConfigService;
    private final UserContext userContext;

    @GetMapping("/product/{productId}")
    public Result<AurumProductRenewConfig> getByProduct(@PathVariable Long productId) {
        return Result.ok(productRenewConfigService.getByProduct(productId));
    }

    @PostMapping
    public Result<Boolean> save(@Valid @RequestBody RenewConfigSaveRequest request) {
        productRenewConfigService.save(request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/product/{productId}")
    public Result<Boolean> deleteByProduct(@PathVariable Long productId) {
        productRenewConfigService.deleteByProduct(productId);
        return Result.ok(Boolean.TRUE);
    }
}
