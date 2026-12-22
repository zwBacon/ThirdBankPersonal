package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.response.IssueListResp;
import com.target.ufs.product.service.v2.ProductIssueQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * T06：期次列表（契约 §2.6）；建立/未成立动作见第 3 轮。
 */
@RestController
@RequestMapping("/v2/products")
@RequiredArgsConstructor
public class ProductIssueV2Controller {

    private final ProductIssueQueryService issueQueryService;

    @GetMapping("/{id}/issues")
    public Result<IssueListResp> list(@PathVariable String id,
                                      @RequestParam(required = false) String issueLifecycleStatus,
                                      @RequestParam(defaultValue = "false") boolean includeHistory) {
        return Result.ok(issueQueryService.get(id, issueLifecycleStatus, includeHistory));
    }
}
