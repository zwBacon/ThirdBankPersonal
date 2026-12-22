package com.target.ufs.product.dto.request.stat;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SalesStatSaveRequest {

    @NotBlank(message = "统计日期不能为空")
    private String statDate;

    private String productId;
    private String productCode;
    private String productName;
    private String channelCode;
    private String salesAmount;
    private String salesCount;
    private String customerCount;
    private String newCustomerCount;
}