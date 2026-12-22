package com.target.ufs.product.dto.v2.request;

import lombok.Data;

/**
 * POST /v2/issues/{issueId}/establish|fail 请求体（契约 §2.6）。
 */
@Data
public class IssueActionRequest {

    private Integer expectedVersion;
    private String idempotencyKey;
    /** establish 专用 */
    private String establishedAt;
    private String amount;
    /** fail 专用 */
    private String failReason;
    private String reason;
}
