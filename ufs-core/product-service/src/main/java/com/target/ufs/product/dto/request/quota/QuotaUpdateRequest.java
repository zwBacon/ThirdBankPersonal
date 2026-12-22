package com.target.ufs.product.dto.request.quota;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 文档 3.10.4 更新额度配置
 * - 仅更新总额度与预警阈值；分配明细走 3.10.5 PUT /product-quotas/{id}/allocs
 * - 产品ID / 发行批次ID 不在 body 中出现，由路径 id 唯一定位
 */
@Data
public class QuotaUpdateRequest {

    @NotBlank(message = "总额度不能为空")
    private String totalAmount;

    private String warnThreshold;
}