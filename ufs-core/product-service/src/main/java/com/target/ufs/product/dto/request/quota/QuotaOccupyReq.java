package com.target.ufs.product.dto.request.quota;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 冻结额度请求（v2.1.0 改造，{@code POST /product-quotas/{id}/occupy}）。
 *
 * <p><b>v2.1.0 变更</b>：+{@code bizNo}（必填，幂等键）/ +{@code allocId}（可选）/ +{@code reason}（可选）。</p>
 */
@Data
public class QuotaOccupyReq {

    /** 冻结金额，正数 */
    @NotBlank(message = "金额不能为空")
    private String amount;

    /** 业务单号（幂等键） */
    @NotBlank(message = "业务单号不能为空")
    private String bizNo;

    /** 分配 ID（可选，按渠道/分行分配时携带） */
    private String allocId;

    /** 冻结原因（可选） */
    @Size(max = 200, message = "冻结原因不能超过 200 字")
    private String reason;
}
