package com.target.ufs.product.service.v2.action;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * 22 个动作的统一入参。
 */
@Data
@Builder
public class ActionRequest {

    private String productId;
    private Integer expectedVersion;
    private String idempotencyKey;
    private Map<String, Object> params;
    private String reason;
    private Map<String, String> operatorContext;
}
