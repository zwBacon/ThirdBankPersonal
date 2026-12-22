package com.target.ufs.product.dto.request.renew;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RenewConfigSaveRequest {

    @NotNull(message = "产品ID不能为空")
    private Long productId;

    private String autoRenewFlag;
    private String renewTermValue;
    private String renewTermUnit;
    private String renewRateType;
    private String renewCustomRate;
    private String notifyBeforeDays;
    private String enabledFlag;
}