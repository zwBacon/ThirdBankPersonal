package com.target.ufs.product.dto.request.renew;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RenewExecuteRequest {

    @NotNull(message = "持有ID不能为空")
    private Long holdingId;

    private String renewAmount;
    private String renewRate;
    private String renewType;
    private String renewDate;
}