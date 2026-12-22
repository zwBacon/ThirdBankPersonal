package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * 轻量状态（动作响应 / state-batch 复用，契约 §2.4 / §2.12）。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductStateLite {

    private String productId;
    private String productCode;
    private Integer version;
    private String lifecycleStage;
    private String salesStatus;
    private String globalListingStatus;
    private ProductStateResp.ApprovalRef currentApproval;
    private ProductStateResp.ParamVersionRef currentParamVersion;
    /** withIssue=1 时返回 */
    private ProductStateResp.IssueSummary issueSummary;
    /** withChannel=1 时返回 */
    private ProductStateResp.ChannelSummary channelPublishSummary;
}
