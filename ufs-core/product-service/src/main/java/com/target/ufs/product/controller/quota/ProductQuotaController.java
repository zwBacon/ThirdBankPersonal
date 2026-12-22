package com.target.ufs.product.controller.quota;

import com.target.ufs.common.core.result.Result;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.config.annotation.Idempotent;
import com.target.ufs.product.dto.request.quota.QuotaAdjustRequest;
import com.target.ufs.product.dto.request.quota.QuotaAllocUpdateRequest;
import com.target.ufs.product.dto.request.quota.QuotaConfirmReq;
import com.target.ufs.product.dto.request.quota.QuotaOccupyReq;
import com.target.ufs.product.dto.request.quota.QuotaReleaseReq;
import com.target.ufs.product.dto.request.quota.QuotaSaveRequest;
import com.target.ufs.product.dto.request.quota.QuotaUpdateRequest;
import com.target.ufs.product.dto.response.common.IdVO;
import com.target.ufs.product.dto.response.quota.FreezeRecordVO;
import com.target.ufs.product.dto.response.quota.QuotaBalanceResp;
import com.target.ufs.product.dto.response.quota.QuotaVO;
import com.target.ufs.product.service.quota.ProductQuotaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 额度管理 Controller（v2.1.0 重构：冻结记录改造）。
 *
 * <p><b>v2.1.0 变更</b>：</p>
 * <ul>
 *   <li>{@code adjust / occupy / release / confirm} 四接口统一返回 {@link QuotaBalanceResp}</li>
 *   <li>{@code occupy / release / confirm} 参数 DTO 拆分（{@code QuotaOccupyReq} / {@code QuotaReleaseReq} / {@code QuotaConfirmReq}）</li>
 *   <li>新增 {@code GET /product-quotas/{quotaId}/freeze-records}</li>
 *   <li>4 个 operate 类 POST 加 {@code @Idempotent}（AOP 层）；Service 层已有 bizNo/requestNo 业务幂等，双层保护</li>
 * </ul>
 */
@RestController
@RequestMapping("/product-quotas")
@RequiredArgsConstructor
public class ProductQuotaController {

    private final ProductQuotaService productQuotaService;
    private final UserContext userContext;

    /* ==================== 查询 ==================== */

    @GetMapping("/{id}")
    public Result<QuotaVO> getDetail(@PathVariable Long id) {
        return Result.ok(productQuotaService.getDetail(id));
    }

    @GetMapping("/issue/{issueId}")
    public Result<List<QuotaVO>> listByIssue(@PathVariable Long issueId) {
        return Result.ok(productQuotaService.listByIssue(issueId));
    }

    /** v2.1.0 新增：查询该额度下未关闭的冻结记录（status != 'CLOSED'） */
    @GetMapping("/{quotaId}/freeze-records")
    public Result<List<FreezeRecordVO>> listFreezeRecords(@PathVariable Long quotaId) {
        return Result.ok(productQuotaService.listFreezeRecords(quotaId));
    }

    /* ==================== 新建 / 更新 ==================== */

    @PostMapping
    @Idempotent
    public Result<IdVO> create(@Valid @RequestBody QuotaSaveRequest request) {
        return Result.ok(IdVO.of(productQuotaService.saveQuota(request, userContext.getOperatorId())));
    }

    @PutMapping("/{id}")
    public Result<Boolean> update(@PathVariable Long id, @Valid @RequestBody QuotaUpdateRequest request) {
        productQuotaService.updateQuota(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    @PutMapping("/{id}/allocs")
    public Result<Boolean> updateAllocs(@PathVariable Long id,
                                        @Valid @RequestBody QuotaAllocUpdateRequest request) {
        productQuotaService.updateAllocs(id, request, userContext.getOperatorId());
        return Result.ok(Boolean.TRUE);
    }

    /* ==================== v2.1.0：4 操作（返回 QuotaBalanceResp） ==================== */

    @PostMapping("/{id}/adjust")
    @Idempotent
    public Result<QuotaBalanceResp> adjust(@PathVariable Long id,
                                           @Valid @RequestBody QuotaAdjustRequest request) {
        return Result.ok(productQuotaService.adjustQuota(id, request, userContext.getOperatorId()));
    }

    @PostMapping("/{id}/occupy")
    @Idempotent
    public Result<QuotaBalanceResp> occupy(@PathVariable Long id,
                                           @Valid @RequestBody QuotaOccupyReq request) {
        return Result.ok(productQuotaService.occupyQuota(id, request, userContext.getOperatorId()));
    }

    @PostMapping("/{id}/release")
    @Idempotent
    public Result<QuotaBalanceResp> release(@PathVariable Long id,
                                            @Valid @RequestBody QuotaReleaseReq request) {
        return Result.ok(productQuotaService.releaseQuota(id, request, userContext.getOperatorId()));
    }

    @PostMapping("/{id}/confirm")
    @Idempotent
    public Result<QuotaBalanceResp> confirm(@PathVariable Long id,
                                            @Valid @RequestBody QuotaConfirmReq request) {
        return Result.ok(productQuotaService.confirmQuota(id, request, userContext.getOperatorId()));
    }
}
