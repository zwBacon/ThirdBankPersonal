package com.target.ufs.product.dto.v2.request;

import lombok.Data;

import java.util.List;

/**
 * POST /v2/products/state-batch 请求（契约 §2.12）。
 */
@Data
public class StateBatchRequest {

    private List<String> ids;
    private Integer withIssue;
    private Integer withChannel;
}
