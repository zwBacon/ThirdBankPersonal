package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.response.LifecycleEventsResp;
import com.target.ufs.product.service.v2.LifecycleEventQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * T12：生命周期事件（契约 §2.13）。
 */
@RestController
@RequestMapping("/v2/product-lifecycles")
@RequiredArgsConstructor
public class LifecycleEventV2Controller {

    private final LifecycleEventQueryService lifecycleEventQueryService;

    @GetMapping("/{productId}/events")
    public Result<LifecycleEventsResp> events(@PathVariable String productId) {
        return Result.ok(lifecycleEventQueryService.get(productId));
    }
}
