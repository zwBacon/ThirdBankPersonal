package com.target.ufs.product.dto.request.quota;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 确认冻结额度占用请求（v2.1.0 改造，{@code POST /product-quotas/{id}/confirm}）。
 *
 * <p>{@code amount} ≤ 该冻结记录 {@code remainingAmount}；{@code bizNo} 指向某条冻结记录。</p>
 */
@Data
public class QuotaConfirmReq {

    /** 确认金额，必须 ≤ 该冻结记录 remainingAmount */
    @NotBlank(message = "金额不能为空")
    private String amount;

    /** 业务单号（指向某条冻结记录） */
    @NotBlank(message = "业务单号不能为空")
    private String bizNo;

    /** 销售单号（可选） */
    private String saleOrderNo;

    /** 备注（可选） */
    @Size(max = 200, message = "备注不能超过 200 字")
    private String reason;
}
