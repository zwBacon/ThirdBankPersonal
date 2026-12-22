package com.target.ufs.product.dto.request.product;

import lombok.Data;

@Data
public class ProductExportRequest {
    private String productCode;
    private String productName;
    private String productStatus;
    private String productType;
    private String riskLevel;
    /** xlsx / pdf */
    private String format;
}