package com.target.ufs.product.controller.approval;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.approval.ApprovalHandleRequest;
import com.target.ufs.product.dto.request.approval.ApprovalSubmitRequest;
import com.target.ufs.product.dto.response.approval.ApprovalInstanceDetailVO;
import com.target.ufs.product.dto.response.change.SubmitResultVO;
import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.approval.AurumApprovalTask;
import com.target.ufs.product.service.approval.ApprovalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/approvals")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalService approvalService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/instances/page")
    public Result<Page<AurumApprovalInstance>> pageInstances(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) Long bizId,
            @RequestParam(required = false) String status) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(approvalService.pageInstances(pageNum, pageSize, bizType, bizId, status));
    }

    @GetMapping("/instances/{id}")
    public Result<ApprovalInstanceDetailVO> instanceDetail(@PathVariable Long id) {
        return Result.ok(approvalService.getInstanceDetail(id));
    }

    @PostMapping("/instances/{id}/withdraw")
    public Result<Boolean> withdraw(@PathVariable Long id) {
        approvalService.withdraw(id, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @GetMapping("/tasks/todo")
    public Result<Page<com.target.ufs.product.dto.response.approval.ApprovalTaskVO>> pageTodoTasks(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String approverId,
            @RequestParam(required = false) String approverRole,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) String urgency,
            @RequestParam(required = false) String lifecycleStage,
            @RequestParam(required = false) String productCatalogId) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(approvalService.pageTodoTasks(pageNum, pageSize, approverId, approverRole,
                status, bizType, urgency, lifecycleStage, productCatalogId));
    }

    @GetMapping("/history/page")
    public Result<Page<com.target.ufs.product.dto.response.approval.ApprovalTaskVO>> pageHistory(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) String result,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        return Result.ok(approvalService.pageHistory(pageNum, pageSize, bizType, result, startDate, endDate));
    }

    @PostMapping("/tasks/handle")
    public Result<Boolean> handle(@Valid @RequestBody ApprovalHandleRequest request) {
        approvalService.handle(request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping("/submit")
    public Result<SubmitResultVO> submit(@Valid @RequestBody ApprovalSubmitRequest request) {
        return Result.ok(approvalService.submit(request, userContext.getOperatorId()));
    }
}
