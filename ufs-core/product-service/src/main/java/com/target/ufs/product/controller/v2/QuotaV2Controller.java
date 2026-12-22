package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.response.QuotaSummaryResp;
import com.target.ufs.product.service.v2.QuotaQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * T08：额度汇总（契约 §2.8）；额度调整类动作见第 3 轮。
 */
@RestController
@RequestMapping("/v2/products")
@RequiredArgsConstructor
public class QuotaV2Controller {

    private final QuotaQueryService quotaQueryService;

    @GetMapping("/{id}/quota-summary")
    public Result<QuotaSummaryResp> summary(@PathVariable String id,
                                            @RequestParam(required = false) String issueId) {
        return Result.ok(quotaQueryService.get(id, issueId));
    }
}
