 package com.target.ufs.product.dto.request.quota;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
 import lombok.Data;

 /**
  * 文档 3.10.4 更新额度配置
  * - 仅更新总额度与预警阈值；分配明细走 3.10.5 PUT /product-quotas/{id}/allocs
  * - 产品ID / 发行批次ID 不在 body 中出现，由路径 id 唯一定位
+ *
+ * <p><b>v2.1.0 变更</b>：+{@code reasonType} / {@code reason} / {@code requestNo}。</p>
  */
 @Data
 public class QuotaAdjustRequest {

    /** 调整金额，正数=上调，负数=下调 */
     @NotBlank(message = "调整金额不能为空")
     private String adjustAmount;

    /** 调整原因类型：MARKETING / RISK / REGULATORY / OTHER */
    @NotBlank(message = "调整原因类型不能为空")
    private String reasonType;

    /** 调整原因（5~200 字） */
    @NotBlank(message = "调整原因不能为空")
    @Size(min = 5, max = 200, message = "调整原因长度必须为 5~200 字")
    private String reason;

    /** 前端生成的幂等号（UUID 风格） */
    @NotBlank(message = "请求号不能为空")
    private String requestNo;
 }
