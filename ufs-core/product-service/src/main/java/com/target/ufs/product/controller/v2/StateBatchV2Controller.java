package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.request.StateBatchRequest;
import com.target.ufs.product.dto.v2.response.ProductStateLite;
import com.target.ufs.product.service.v2.StateBatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * T11：台账批量状态（契约 §2.12）。
 */
@RestController
@RequestMapping("/v2/products")
@RequiredArgsConstructor
public class StateBatchV2Controller {

    private final StateBatchService stateBatchService;

    @PostMapping("/state-batch")
    public Result<Map<String, ProductStateLite>> batch(@RequestBody StateBatchRequest request) {
        return Result.ok(stateBatchService.batch(request));
    }
}
