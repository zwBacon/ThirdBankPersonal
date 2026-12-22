package com.target.ufs.product.dto.v2.request;

import lombok.Data;

import java.util.Map;

/**
 * POST /v2/products/{id}/actions/{actionCode} 请求体（契约 §2.4）。
 */
@Data
public class ProductActionRequest {

    private Integer expectedVersion;
    private String idempotencyKey;
    private Map<String, Object> params;
    private String reason;
    private Map<String, String> operatorContext;
}
