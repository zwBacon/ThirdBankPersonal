package com.target.ufs.product.dto.request.rate;

import lombok.Data;

@Data
public class RateSimulateRequest {
    private String amount;
    private String termKey;
    private String amountKey;
    /** NORMAL / NEW / VIP */
    private String customerType;
    private String channelCode;
}