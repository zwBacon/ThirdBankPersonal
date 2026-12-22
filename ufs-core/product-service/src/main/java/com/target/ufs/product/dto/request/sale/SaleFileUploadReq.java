package com.target.ufs.product.dto.request.sale;

import lombok.Data;

@Data
public class SaleFileUploadReq {

    private String productId;
    private String fileType;
    private String fileUrl;
    private String fileName;
    private String fileSize;
}
