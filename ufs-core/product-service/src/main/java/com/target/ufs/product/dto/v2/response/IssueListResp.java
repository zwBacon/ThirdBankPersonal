package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * GET /v2/products/{id}/issues 响应（契约 §2.6）。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class IssueListResp {

    private List<Issue> list;
    private int total;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Issue {
        private String issueId;
        private String issueCode;
        private String issueName;
        private String status;
        private String raiseStartDate;
        private String raiseEndDate;
        private String establishCondition;
        private String plannedAmount;
        private String subscribedAmount;
        private String quotaTotal;
        private String quotaAvailable;
        private String rateSummary;
        private String paramVersionId;
        private String attachmentVersionId;
        private List<Channel> channels;
        private String saleMode;
        private String saleLabel;
        private List<Action> allowedActions;
        private List<BlockingReason> blockingReasons;
    }

    @Data
    public static class Channel {
        private String channelCode;
        private String publishStatus;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Action {
        private String code;
        private String label;
        private boolean enabled;
        private String reasonCode;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BlockingReason {
        private String code;
        private String message;
    }
}
