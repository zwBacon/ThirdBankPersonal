package com.target.ufs.product.controller.approval;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.approval.ApprovalFlowSaveRequest;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.entity.approval.AurumApprovalFlow;
import com.target.ufs.product.service.approval.ApprovalFlowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/approval-flows")
@RequiredArgsConstructor
public class ApprovalFlowController {

    private final ApprovalFlowService approvalFlowService;
    private final UserContext userContext;
    private final ProductBizProperties bizProps;

    @GetMapping("/page")
    public Result<Page<AurumApprovalFlow>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String bizType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String enabledFlag) {
        pageSize = (pageSize == null || pageSize <= 0) ? bizProps.getDefaultPageSize() : pageSize;
        String resolved = status;
        if (resolved == null && enabledFlag != null) {
            resolved = "TRUE".equalsIgnoreCase(enabledFlag) ? "ACTIVE" : "DISABLED";
        }
        return Result.ok(approvalFlowService.page(pageNum, pageSize, keyword, bizType, resolved));
    }

    @GetMapping("/{id}")
    public Result<AurumApprovalFlow> detail(@PathVariable Long id) {
        return Result.ok(approvalFlowService.detail(id));
    }

    @GetMapping("/enabled")
    public Result<AurumApprovalFlow> enabled(@RequestParam String bizType) {
        return Result.ok(approvalFlowService.findEnabledByBizType(bizType));
    }

    @GetMapping("/node-refs")
    public Result<Long> nodeRefs(@RequestParam String targetType, @RequestParam Long targetId) {
        return Result.ok(approvalFlowService.countNodeRefs(targetType, targetId));
    }

    @PutMapping("/{id}/enabled")
    public Result<Boolean> toggleEnabled(@PathVariable Long id,
                                         @RequestParam String enabledFlag) {
        approvalFlowService.toggleEnabled(id, enabledFlag, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PutMapping("/{id}/status")
    public Result<Boolean> toggleStatus(@PathVariable Long id, @RequestParam String status) {
        approvalFlowService.toggleEnabled(id, status, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PostMapping
    public Result<IdVO> create(@Valid @RequestBody ApprovalFlowSaveRequest request) {
        return Result.ok(IdVO.of(approvalFlowService.create(request, userContext.getOperatorId())));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @Valid @RequestBody ApprovalFlowSaveRequest request) {
        approvalFlowService.update(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        approvalFlowService.delete(id);
        return Result.ok(Boolean.TRUE);
    }
}
