package com.target.ufs.product.dto.response.product;

import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 产品三维状态计数（BACKEND_V2 §4.1）。
 * <pre>data = { lifecycleCount: {...}, approvalCount: {...}, channelCount: {...} }</pre>
 */
@Data
public class ProductStatusCountVO {

    private Map<String, String> lifecycleCount = new LinkedHashMap<>();
    private Map<String, String> approvalCount = new LinkedHashMap<>();
    private Map<String, String> channelCount = new LinkedHashMap<>();
}
