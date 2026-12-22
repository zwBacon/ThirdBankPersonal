package com.target.ufs.product.dto.request.stat;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProfitStatSaveRequest {

    @NotBlank(message = "统计日期不能为空")
    private String statDate;

    private String productId;
    private String productCode;
    private String productName;
    private String costRate;
    private String yieldRate;
    private String spreadRate;
    private String volume;
    private String profitAmount;
    private String trendType;
    private String trendValue;
}