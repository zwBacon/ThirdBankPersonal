package com.target.ufs.product.controller.quota;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.entity.quota.AurumProductQuotaChangeLog;
import com.target.ufs.product.service.quota.ProductQuotaChangeLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/quota-change-logs")
@RequiredArgsConstructor
public class ProductQuotaChangeLogController {

    private final ProductQuotaChangeLogService productQuotaChangeLogService;

    @GetMapping("/quota/{quotaId}")
    public Result<List<AurumProductQuotaChangeLog>> listByQuota(@PathVariable Long quotaId) {
        return Result.ok(productQuotaChangeLogService.listByQuota(quotaId));
    }

    @GetMapping("/issue/{issueId}")
    public Result<List<AurumProductQuotaChangeLog>> listByIssue(@PathVariable Long issueId) {
        return Result.ok(productQuotaChangeLogService.listByIssue(issueId));
    }
}
