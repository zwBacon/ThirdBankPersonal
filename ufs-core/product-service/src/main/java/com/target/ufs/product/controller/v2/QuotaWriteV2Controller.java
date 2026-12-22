package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.request.QuotaWriteRequest;
import com.target.ufs.product.dto.v2.response.QuotaSummaryResp;
import com.target.ufs.product.service.v2.QuotaCommandService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * T17：额度写接口（契约 §2.8）。
 */
@RestController
@RequestMapping("/v2/products")
@RequiredArgsConstructor
public class QuotaWriteV2Controller {

    private final QuotaCommandService commandService;

    @PutMapping("/{id}/quota")
    public Result<QuotaSummaryResp> updateQuota(@PathVariable String id,
                                                @RequestBody QuotaWriteRequest body) {
        return Result.ok(commandService.updateQuota(id, body));
    }

    @PutMapping("/{id}/quota/channels")
    public Result<QuotaSummaryResp> updateChannels(@PathVariable String id,
                                                   @RequestBody QuotaWriteRequest body) {
        return Result.ok(commandService.updateChannels(id, body));
    }
}
