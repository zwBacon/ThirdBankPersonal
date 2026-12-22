package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.dto.v2.request.QuotaWriteRequest;
import com.target.ufs.product.dto.v2.response.QuotaSummaryResp;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.entity.quota.AurumProductQuotaAlloc;
import com.target.ufs.product.mapper.quota.AurumProductQuotaAllocMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaMapper;
import com.target.ufs.product.service.v2.support.AuditLogWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * T17：额度写接口（契约 §2.8）。
 *
 * <p>真源 {@code aurum_product_quota}（产品行 issue_id 为空）；
 * {@code quota_control=FALSE} 时总额度落 0 且不参与校验。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuotaCommandService {

    private final ProductStateQueryService stateQueryService;
    private final QuotaQueryService quotaQueryService;
    private final AurumProductQuotaMapper quotaMapper;
    private final AurumProductQuotaAllocMapper allocMapper;
    private final AuditLogWriter auditLogWriter;

    @Transactional
    public QuotaSummaryResp updateQuota(String productId, QuotaWriteRequest req) {
        AurumProduct p = stateQueryService.load(productId);
        AurumProductQuota quota = productQuota(p);

        boolean control = !"FALSE".equalsIgnoreCase(req.getQuotaControl())
                && !"0".equals(req.getQuotaControl());
        BigDecimal total = control ? num(req.getTotalAmount()) : BigDecimal.ZERO;
        BigDecimal sold = num(quota.getSoldAmount());
        BigDecimal frozen = num(quota.getFrozenAmount());
        if (control && total.compareTo(sold.add(frozen)) < 0) {
            throw new V2BizException(ErrorCodeEnum.QUOTA_TOTAL_LESS_THAN_USED);
        }

        String oldTotal = quota.getTotalAmount();
        quota.setQuotaControl(control ? "TRUE" : "FALSE");
        quota.setTotalAmount(money(total));
        quota.setWarnThreshold(money(num(req.getWarnThreshold())));
        quota.setAvailableAmount(money(total.subtract(sold).subtract(frozen)));
        quotaMapper.updateById(quota);

        auditLogWriter.success("quota-update", AuditOperationTypeEnum.QUOTA_ADJUST.name(), p,
                "额度配置", oldTotal, quota.getTotalAmount());
        return quotaQueryService.get(p.getProductCode(), null);
    }

    @Transactional
    public QuotaSummaryResp updateChannels(String productId, QuotaWriteRequest req) {
        AurumProduct p = stateQueryService.load(productId);
        AurumProductQuota quota = productQuota(p);
        List<QuotaWriteRequest.Channel> channels = req.getChannels() == null ? List.of() : req.getChannels();

        BigDecimal sum = BigDecimal.ZERO;
        for (QuotaWriteRequest.Channel channel : channels) {
            if (channel.getChannelCode() == null || channel.getChannelCode().isBlank()) {
                throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                        Map.of("fieldErrors", List.of(
                                Map.of("fieldCode", "channels[].channelCode", "code", "REQUIRED"))));
            }
            if (num(channel.getAllocAmount()).signum() < 0) {
                throw new V2BizException(ErrorCodeEnum.QUOTA_FIELD_NEGATIVE, channel.getChannelCode());
            }
            sum = sum.add(num(channel.getAllocAmount()));
        }
        if (ProductStateQueryService.isTrue(quota.getQuotaControl())
                && sum.compareTo(num(quota.getTotalAmount())) > 0) {
            throw new V2BizException(ErrorCodeEnum.QUOTA_ALLOC_SUM_EXCEED);
        }

        for (QuotaWriteRequest.Channel channel : channels) {
            AurumProductQuotaAlloc alloc = allocMapper.selectOne(
                    Wrappers.<AurumProductQuotaAlloc>lambdaQuery()
                            .eq(AurumProductQuotaAlloc::getQuotaId, String.valueOf(quota.getId()))
                            .eq(AurumProductQuotaAlloc::getAllocTargetCode, channel.getChannelCode())
                            .last("limit 1"));
            BigDecimal allocAmount = num(channel.getAllocAmount());
            if (alloc == null) {
                alloc = new AurumProductQuotaAlloc();
                alloc.setQuotaId(String.valueOf(quota.getId()));
                alloc.setIssueId(quota.getIssueId());
                alloc.setAllocType("CHANNEL");
                alloc.setAllocTargetCode(channel.getChannelCode());
                alloc.setAllocTargetName(channel.getChannelCode());
                alloc.setTotalAmount(money(allocAmount));
                alloc.setSoldAmount("0.00");
                alloc.setFrozenAmount("0.00");
                allocMapper.insert(alloc);
            } else {
                BigDecimal used = num(alloc.getSoldAmount()).add(num(alloc.getFrozenAmount()));
                if (allocAmount.compareTo(used) < 0) {
                    throw new V2BizException(ErrorCodeEnum.QUOTA_ALLOC_LESS_THAN_USED,
                            channel.getChannelCode());
                }
                alloc.setTotalAmount(money(allocAmount));
                allocMapper.updateById(alloc);
            }
        }

        auditLogWriter.success("quota-channels-update", AuditOperationTypeEnum.QUOTA_ADJUST.name(), p,
                "渠道额度配置", null, String.valueOf(channels.size()));
        return quotaQueryService.get(p.getProductCode(), null);
    }

    // ==================== 内部 ====================

    private AurumProductQuota productQuota(AurumProduct p) {
        AurumProductQuota quota = quotaMapper.selectOne(Wrappers.<AurumProductQuota>lambdaQuery()
                .eq(AurumProductQuota::getProductId, p.getProductCode())
                .isNull(AurumProductQuota::getIssueId)
                .last("limit 1"));
        if (quota == null) {
            quota = new AurumProductQuota();
            quota.setProductId(p.getProductCode());
            quota.setQuotaControl("TRUE");
            quota.setTotalAmount("0.00");
            quota.setSoldAmount("0.00");
            quota.setFrozenAmount("0.00");
            quota.setAvailableAmount("0.00");
            quotaMapper.insert(quota);
        }
        return quota;
    }

    private BigDecimal num(String v) {
        return v == null || v.isBlank() ? BigDecimal.ZERO : new BigDecimal(v);
    }

    private String money(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
