package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.dto.v2.response.QuotaSummaryResp;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.entity.quota.AurumProductQuotaAlloc;
import com.target.ufs.product.entity.quota.AurumProductQuotaFreezeRecord;
import com.target.ufs.product.mapper.issue.AurumProductIssueMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaAllocMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaFreezeRecordMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaMapper;
import com.target.ufs.product.service.v2.guard.GuardContext;
import com.target.ufs.product.service.v2.guard.GuardEvaluator;
import com.target.ufs.product.service.v2.guard.GuardRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * T08：额度汇总（契约 §2.8）。
 *
 * <p>额度真源只有 {@code aurum_product_quota}（产品行 issue_id 为空，期次行 issue_id 非空）；
 * {@code control=false} 时金额全部 "0.00" 且不返回动作。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuotaQueryService {

    private static final List<ProductActionCodeEnum> QUOTA_ACTIONS = List.of(
            ProductActionCodeEnum.ADJUST_QUOTA,
            ProductActionCodeEnum.OCCUPY_QUOTA,
            ProductActionCodeEnum.RELEASE_QUOTA,
            ProductActionCodeEnum.CONFIRM_QUOTA);

    private static final Map<String, List<String>> REQUIRED_PARAMS = Map.of(
            "adjust-quota", List.of("amount", "changeType", "reason"),
            "occupy-quota", List.of("amount", "channelCode", "bizRef"),
            "release-quota", List.of("freezeRecordId"),
            "confirm-quota", List.of("freezeRecordId"));

    private final ProductStateQueryService stateQueryService;
    private final AurumProductQuotaMapper quotaMapper;
    private final AurumProductQuotaAllocMapper allocMapper;
    private final AurumProductQuotaFreezeRecordMapper freezeRecordMapper;
    private final AurumProductIssueMapper issueMapper;
    private final GuardEvaluator guardEvaluator;

    @Transactional(readOnly = true)
    public QuotaSummaryResp get(String productId, String issueId) {
        AurumProduct p = stateQueryService.load(productId);
        String productCode = p.getProductCode();

        AurumProductQuota productQuota = quotaMapper.selectOne(Wrappers.<AurumProductQuota>lambdaQuery()
                .eq(AurumProductQuota::getProductId, productCode)
                .isNull(AurumProductQuota::getIssueId)
                .last("limit 1"));

        boolean control = productQuota == null || ProductStateQueryService.isTrue(productQuota.getQuotaControl());

        QuotaSummaryResp resp = new QuotaSummaryResp();
        resp.setControl(control);
        resp.setProduct(productQuota(control, productQuota));

        List<AurumProductQuota> issueQuotas = quotaMapper.selectList(Wrappers.<AurumProductQuota>lambdaQuery()
                .eq(AurumProductQuota::getProductId, productCode)
                .isNotNull(AurumProductQuota::getIssueId)
                .eq(issueId != null && !issueId.isBlank(), AurumProductQuota::getIssueId, issueId)
                .orderByAsc(AurumProductQuota::getId));
        resp.setIssues(issueQuotas(control, issueQuotas));
        resp.setChannels(channels(control, productQuota));
        resp.setFreezeRecords(freezeRecords(control, productQuota, issueQuotas));

        if (!control) {
            resp.setAllowedActions(List.of());
            resp.setBlockingReasons(List.of());
            return resp;
        }

        GuardContext ctx = stateQueryService.buildContext(p);
        resp.setAllowedActions(allowedActions(ctx));
        resp.setBlockingReasons(blockingReasons(ctx));
        return resp;
    }

    // ==================== 组装 ====================

    private QuotaSummaryResp.ProductQuota productQuota(boolean control, AurumProductQuota q) {
        QuotaSummaryResp.ProductQuota out = new QuotaSummaryResp.ProductQuota();
        out.setUnit("元");
        if (q == null || !control) {
            out.setTotalAmount("0.00");
            out.setUsedAmount("0.00");
            out.setAvailableAmount("0.00");
            out.setWarnThreshold("0.00");
            return out;
        }
        BigDecimal total = num(q.getTotalAmount());
        BigDecimal used = num(q.getSoldAmount()).add(num(q.getFrozenAmount()));
        out.setTotalAmount(money(total));
        out.setUsedAmount(money(used));
        out.setAvailableAmount(money(q.getAvailableAmount() == null
                ? total.subtract(used) : num(q.getAvailableAmount())));
        out.setWarnThreshold(money(q.getWarnThreshold()));
        return out;
    }

    private List<QuotaSummaryResp.IssueQuota> issueQuotas(boolean control, List<AurumProductQuota> quotas) {
        if (quotas.isEmpty()) {
            return List.of();
        }
        List<String> issueIds = quotas.stream()
                .map(AurumProductQuota::getIssueId)
                .filter(id -> id != null && !id.isBlank())
                .toList();
        Map<String, String> statusById = new HashMap<>();
        if (!issueIds.isEmpty()) {
            for (AurumProductIssue issue : issueMapper.selectList(Wrappers.<AurumProductIssue>lambdaQuery()
                    .in(AurumProductIssue::getIssueCode, issueIds))) {
                statusById.put(issue.getIssueCode(), issue.getIssueLifecycleStatus());
            }
        }
        List<QuotaSummaryResp.IssueQuota> list = new ArrayList<>();
        for (AurumProductQuota q : quotas) {
            QuotaSummaryResp.IssueQuota out = new QuotaSummaryResp.IssueQuota();
            out.setIssueId(q.getIssueId());
            out.setStatus(statusById.get(q.getIssueId()));
            if (control) {
                BigDecimal total = num(q.getTotalAmount());
                BigDecimal used = num(q.getSoldAmount()).add(num(q.getFrozenAmount()));
                out.setTotalAmount(money(total));
                out.setUsedAmount(money(used));
                out.setAvailableAmount(money(q.getAvailableAmount() == null
                        ? total.subtract(used) : num(q.getAvailableAmount())));
            } else {
                out.setTotalAmount("0.00");
                out.setUsedAmount("0.00");
                out.setAvailableAmount("0.00");
            }
            list.add(out);
        }
        return list;
    }

    private List<QuotaSummaryResp.ChannelQuota> channels(boolean control, AurumProductQuota productQuota) {
        if (productQuota == null || productQuota.getId() == null) {
            return List.of();
        }
        List<AurumProductQuotaAlloc> rows = allocMapper.selectList(Wrappers.<AurumProductQuotaAlloc>lambdaQuery()
                .eq(AurumProductQuotaAlloc::getQuotaId, String.valueOf(productQuota.getId())));
        List<QuotaSummaryResp.ChannelQuota> list = new ArrayList<>();
        for (AurumProductQuotaAlloc row : rows) {
            if (row.getAllocTargetCode() == null || row.getAllocTargetCode().isBlank()) {
                continue;
            }
            QuotaSummaryResp.ChannelQuota out = new QuotaSummaryResp.ChannelQuota();
            out.setChannelCode(row.getAllocTargetCode());
            if (control) {
                BigDecimal total = num(row.getTotalAmount());
                BigDecimal used = num(row.getSoldAmount()).add(num(row.getFrozenAmount()));
                out.setAllocAmount(money(total));
                out.setUsedAmount(money(used));
                out.setAvailableAmount(money(total.subtract(used)));
            } else {
                out.setAllocAmount("0.00");
                out.setUsedAmount("0.00");
                out.setAvailableAmount("0.00");
            }
            list.add(out);
        }
        return list;
    }

    private List<QuotaSummaryResp.FreezeRecord> freezeRecords(boolean control, AurumProductQuota productQuota,
                                                              List<AurumProductQuota> issueQuotas) {
        if (!control) {
            return List.of();
        }
        List<String> quotaIds = new ArrayList<>();
        if (productQuota != null && productQuota.getId() != null) {
            quotaIds.add(String.valueOf(productQuota.getId()));
        }
        for (AurumProductQuota q : issueQuotas) {
            if (q.getId() != null) {
                quotaIds.add(String.valueOf(q.getId()));
            }
        }
        if (quotaIds.isEmpty()) {
            return List.of();
        }
        List<AurumProductQuotaFreezeRecord> rows = freezeRecordMapper.selectList(
                Wrappers.<AurumProductQuotaFreezeRecord>lambdaQuery()
                        .in(AurumProductQuotaFreezeRecord::getQuotaId, quotaIds)
                        .orderByDesc(AurumProductQuotaFreezeRecord::getCreatedAt)
                        .last("limit 50"));
        List<QuotaSummaryResp.FreezeRecord> list = new ArrayList<>();
        for (AurumProductQuotaFreezeRecord row : rows) {
            QuotaSummaryResp.FreezeRecord out = new QuotaSummaryResp.FreezeRecord();
            out.setFreezeId(row.getId() == null ? null : String.valueOf(row.getId()));
            out.setAmount(money(row.getFreezeAmount()));
            out.setStatus(row.getStatus());
            out.setBizRef(row.getBizNo());
            out.setCreatedAt(row.getCreatedAt());
            list.add(out);
        }
        return list;
    }

    private List<QuotaSummaryResp.Action> allowedActions(GuardContext ctx) {
        List<QuotaSummaryResp.Action> list = new ArrayList<>();
        for (ProductActionCodeEnum action : QUOTA_ACTIONS) {
            List<GuardRule.Violation> violations = guardEvaluator.evaluate(action, ctx);
            QuotaSummaryResp.Action out = new QuotaSummaryResp.Action();
            out.setCode(action.getCode());
            out.setLabel(action.getLabel());
            out.setEnabled(violations.isEmpty());
            out.setReasonCode(violations.isEmpty() ? null : violations.get(0).code());
            out.setRequiredParams(REQUIRED_PARAMS.getOrDefault(action.getCode(), List.of()));
            list.add(out);
        }
        return list;
    }

    private List<QuotaSummaryResp.BlockingReason> blockingReasons(GuardContext ctx) {
        Map<String, QuotaSummaryResp.BlockingReason> dedup = new LinkedHashMap<>();
        for (ProductActionCodeEnum action : QUOTA_ACTIONS) {
            for (GuardRule.Violation v : guardEvaluator.evaluate(action, ctx)) {
                dedup.putIfAbsent(v.code() + "|" + v.field(), reason(v));
            }
        }
        return new ArrayList<>(dedup.values());
    }

    private QuotaSummaryResp.BlockingReason reason(GuardRule.Violation v) {
        QuotaSummaryResp.BlockingReason r = new QuotaSummaryResp.BlockingReason();
        r.setCode(v.code());
        r.setField(v.field());
        r.setMessage(v.message());
        return r;
    }

    // ==================== 数值 ====================

    private BigDecimal num(String v) {
        return v == null || v.isBlank() ? BigDecimal.ZERO : new BigDecimal(v);
    }

    private String money(String v) {
        return money(num(v));
    }

    private String money(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
