package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.response.ProductStateResp;
import com.target.ufs.product.service.v2.ProductStateQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * T02：产品六组状态聚合（契约 §2.3）。
 *
 * <p>{@code GET /v2/products/{id}/state}，{@code id} 支持产品编码或数字主键。</p>
 * <p>{@code withIssue/withChannel/withQuota} 传 1 时附带对应子结构，默认 0 保持轻量。</p>
 */
@RestController
@RequestMapping("/v2/products")
@RequiredArgsConstructor
public class ProductStateV2Controller {

    private final ProductStateQueryService stateQueryService;

    @GetMapping("/{id}/state")
    public Result<ProductStateResp> state(@PathVariable String id,
                                          @RequestParam(defaultValue = "0") int withIssue,
                                          @RequestParam(defaultValue = "0") int withChannel,
                                          @RequestParam(defaultValue = "0") int withQuota) {
        return Result.ok(stateQueryService.get(id, withIssue == 1, withChannel == 1, withQuota == 1));
    }
}
