package com.target.ufs.product.dto.response.quota;

import lombok.Data;

/**
 * 额度余额响应（v2.1.0 新增）。
 *
 * <p>adjust / occupy / release / confirm 四接口统一返回此结构。</p>
 * <p>前端直接用该响应更新页面，不做本地计算。</p>
 */
@Data
public class QuotaBalanceResp {

    /** 额度 ID */
    private String quotaId;

    /** 最新总额度 */
    private String totalAmount;

    /** 最新已售金额 */
    private String soldAmount;

    /** 最新冻结总额（所有未关闭冻结记录的 remainingAmount 之和） */
    private String frozenAmount;

    /** 最新剩余可用 = totalAmount - soldAmount - frozenAmount */
    private String remainingAmount;

    public static QuotaBalanceResp of(String quotaId, String total, String sold,
                                      String frozen, String remaining) {
        QuotaBalanceResp r = new QuotaBalanceResp();
        r.setQuotaId(quotaId);
        r.setTotalAmount(total);
        r.setSoldAmount(sold);
        r.setFrozenAmount(frozen);
        r.setRemainingAmount(remaining);
        return r;
    }
}
