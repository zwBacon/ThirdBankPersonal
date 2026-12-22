package com.target.ufs.product.controller.v2;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.dto.v2.response.ApprovalContextResp;
import com.target.ufs.product.service.v2.ApprovalContextService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * T09：审批聚合上下文（契约 §2.10）。
 */
@RestController
@RequestMapping("/v2/approvals/instances")
@RequiredArgsConstructor
public class ApprovalContextV2Controller {

    private final ApprovalContextService approvalContextService;

    @GetMapping("/{id}/context")
    public Result<ApprovalContextResp> context(@PathVariable String id) {
        return Result.ok(approvalContextService.get(id));
    }
}
