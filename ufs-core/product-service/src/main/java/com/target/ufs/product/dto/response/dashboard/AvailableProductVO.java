package com.target.ufs.product.dto.response.dashboard;

import lombok.Data;

/** 可售产品货架行（BACKEND_V2 §4.8，按渠道展开）。 */
@Data
public class AvailableProductVO {

    private String productId;
    private String productCode;
    private String productName;
    private String catalogName;
    private String customerSegment;
    private String riskLevel;
    private String lifecycleStage;
    private String channelCode;
    private String channelName;
    private String publishFlag;
}
