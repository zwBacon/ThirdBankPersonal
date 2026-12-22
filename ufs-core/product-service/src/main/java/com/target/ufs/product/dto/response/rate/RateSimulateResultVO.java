package com.target.ufs.product.dto.response.rate;

import lombok.Data;

@Data
public class RateSimulateResultVO {
    private String appliedRate;
    private String interest;
    private String bankCost;
    private String assetYield;
    private String spread;
    private String spreadRate;
}