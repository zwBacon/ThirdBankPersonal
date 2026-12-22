package com.target.ufs.product.dto.request.fee;

import lombok.Data;

@Data
public class FeeSimulateRequest {
    /** OPEN / WITHDRAW / TRANSFER */
    private String scene;
    private String amount;
    private String isVip;
    private String isNewCustomer;
}