package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * GET /v2/products/{id}/quota-summary 响应（契约 §2.8）。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class QuotaSummaryResp {

    private boolean control;
    private ProductQuota product;
    private List<IssueQuota> issues;
    private List<ChannelQuota> channels;
    private List<FreezeRecord> freezeRecords;
    private List<Action> allowedActions;
    private List<BlockingReason> blockingReasons;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ProductQuota {
        private String totalAmount;
        private String usedAmount;
        private String availableAmount;
        private String warnThreshold;
        private String unit;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class IssueQuota {
        private String issueId;
        private String totalAmount;
        private String usedAmount;
        private String availableAmount;
        private String status;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ChannelQuota {
        private String channelCode;
        private String allocAmount;
        private String usedAmount;
        private String availableAmount;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class FreezeRecord {
        private String freezeId;
        private String amount;
        private String status;
        private String bizRef;
        private String createdAt;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Action {
        private String code;
        private String label;
        private boolean enabled;
        private String reasonCode;
        private List<String> requiredParams;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BlockingReason {
        private String code;
        private String field;
        private String message;
    }
}
