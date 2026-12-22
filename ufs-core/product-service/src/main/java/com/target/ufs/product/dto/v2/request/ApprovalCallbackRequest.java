package com.target.ufs.product.dto.v2.request;

import lombok.Data;

/**
 * POST /v2/internal/approvals/callback 请求体（契约 §2.15）。
 */
@Data
public class ApprovalCallbackRequest {

    private String approvalNo;
    private String result;
    private String opinion;
    private String operatorId;
    private String operatedAt;
}
