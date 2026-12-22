package com.target.ufs.product.controller.lifecycle;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.dto.request.lifecycle.LifecycleCreateRequest;
import com.target.ufs.product.entity.lifecycle.AurumProductLifecycle;
import com.target.ufs.product.service.lifecycle.ProductLifecycleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/product-lifecycles")
@RequiredArgsConstructor
public class ProductLifecycleController {

    private final ProductLifecycleService productLifecycleService;
    private final UserContext userContext;

    @GetMapping("/{productId}")
    public Result<List<AurumProductLifecycle>> listByProduct(@PathVariable Long productId) {
        return Result.ok(productLifecycleService.listByProduct(productId));
    }

    @PostMapping
    public Result<Boolean> create(@Valid @RequestBody LifecycleCreateRequest request) {
        productLifecycleService.create(request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }
}
