package com.target.ufs.product.controller.issue;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.dto.request.issue.IssueCancelRequest;
import com.target.ufs.product.dto.request.issue.ProductIssuePageRequest;
import com.target.ufs.product.dto.request.issue.ProductIssueSaveRequest;
import com.target.ufs.product.dto.response.common.CountsVO;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.dto.response.issue.ComplianceCheckResultVO;
import com.target.ufs.product.dto.response.issue.ProductIssueDetailVO;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.service.issue.ProductIssueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/product-issues")
@RequiredArgsConstructor
public class ProductIssueController {

    private final ProductIssueService productIssueService;
    private final UserContext userContext;

    @GetMapping("/page")
    public Result<Page<AurumProductIssue>> page(ProductIssuePageRequest request) {
        return Result.ok(productIssueService.pageIssues(request));
    }

    @GetMapping("/status-count")
    public Result<CountsVO> statusCount(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) String issueStatus,
            @RequestParam(required = false) String issueName) {
        return Result.ok(CountsVO.of(
                productIssueService.statusCount(productId, issueStatus, issueName)));
    }

    @GetMapping("/{id}")
    public Result<ProductIssueDetailVO> detail(@PathVariable Long id) {
        return Result.ok(productIssueService.getDetail(id));
    }

    @PostMapping
    public Result<IdVO> create(@Valid @RequestBody ProductIssueSaveRequest request) {
        return Result.ok(IdVO.of(productIssueService.createIssue(request, userContext.getOperatorId())));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @Valid @RequestBody ProductIssueSaveRequest request) {
        productIssueService.updateIssue(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        productIssueService.deleteIssue(id);
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/start")
    public Result<Boolean> start(@PathVariable Long id) {
        productIssueService.startIssue(id, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/cancel")
    public Result<Boolean> cancel(@PathVariable Long id, @RequestBody IssueCancelRequest request) {
        productIssueService.cancelIssue(id, request.getCancelReason(), userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/{id}/compliance-check")
    public Result<ComplianceCheckResultVO> complianceCheck(@PathVariable Long id) {
        return Result.ok(productIssueService.complianceCheck(id, userContext.getOperatorId()));
    }
}
