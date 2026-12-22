package com.target.ufs.product.dto.response.quota;

import com.target.ufs.product.entity.quota.AurumProductQuotaFreezeRecord;
import lombok.Data;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 冻结记录 VO（v2.1.0 新增，{@code GET /product-quotas/{quotaId}/freeze-records}）。
 *
 * <p>{@code remaining = freezeAmount - confirmedAmount - releasedAmount}。</p>
 */
@Data
public class FreezeRecordVO {

    private String id;
    private String bizNo;
    private String freezeAmount;
    private String confirmedAmount;
    private String releasedAmount;
    private String remainingAmount;
    private String status;
    private String reason;
    private String createdAt;

    public static FreezeRecordVO of(AurumProductQuotaFreezeRecord e) {
        if (e == null) return null;
        FreezeRecordVO v = new FreezeRecordVO();
        v.setId(String.valueOf(e.getId()));
        v.setBizNo(e.getBizNo());
        v.setFreezeAmount(e.getFreezeAmount());
        v.setConfirmedAmount(e.getConfirmedAmount());
        v.setReleasedAmount(e.getReleasedAmount());

        BigDecimal freeze = safe(e.getFreezeAmount());
        BigDecimal confirmed = safe(e.getConfirmedAmount());
        BigDecimal released = safe(e.getReleasedAmount());
        v.setRemainingAmount(freeze.subtract(confirmed).subtract(released)
                .setScale(2, RoundingMode.HALF_UP).toPlainString());

        v.setStatus(e.getStatus());
        v.setReason(e.getReason());
        v.setCreatedAt(e.getCreatedAt());
        return v;
    }

    private static BigDecimal safe(String v) {
        if (v == null || v.isBlank()) return BigDecimal.ZERO;
        try { return new BigDecimal(v); } catch (Exception e) { return BigDecimal.ZERO; }
    }
}
