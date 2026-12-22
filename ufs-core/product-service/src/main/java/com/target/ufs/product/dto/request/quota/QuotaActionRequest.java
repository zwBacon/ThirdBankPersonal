package com.target.ufs.product.dto.request.quota;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 通用额度操作请求（v1.0.1）。
 *
 * @deprecated v2.1.0 起拆分：occupy 用 {@link QuotaOccupyReq}；
 * release 用 {@link QuotaReleaseReq}；confirm 用 {@link QuotaConfirmReq}。
 * 保留本类仅为兼容旧调用方（Service 层不再接收），新代码禁用。
 */
@Data
@Deprecated
public class QuotaActionRequest {

    @NotBlank(message = "金额不能为空")
    private String amount;
}
