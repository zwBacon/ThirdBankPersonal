package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * GET /v2/products/{id}/state 响应（契约 §2.3）。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProductStateResp {

    private String productId;
    private String productCode;
    private String productName;
    private String productTypeSnapshot;
    private String businessLine;
    private String catalogNodeId;
    private Integer version;
    private String lifecycleStage;
    private String salesStatus;
    private String globalListingStatus;
    private Boolean suspendFlag;

    private ApprovalRef currentApproval;
    private ApprovalRef lastApprovedApproval;
    private ParamVersionRef currentParamVersion;
    private ChannelSummary channelPublishSummary;
    private IssueSummary issueSummary;
    private QuotaSummary quotaSummary;
    private AttachmentSummary attachmentSummary;

    private List<AllowedAction> allowedActions;
    private List<BlockingReason> blockingReasons;
    private Integer actionsVersion;
    private String updatedAt;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ApprovalRef {
        private String type;
        private String status;
        private String instanceId;
        private String submittedAt;
        private String completedAt;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ParamVersionRef {
        private Integer no;
        private String status;
        private String versionId;
        private String publishedAt;
    }

    @Data
    public static class ChannelSummary {
        private int total;
        private int published;
        private int notPublished;
        private int offline;
    }

    @Data
    public static class IssueSummary {
        private int total;
        private int raising;
        private int established;
        private int inForce;
        private int failed;
        private int terminated;
    }

    @Data
    public static class QuotaSummary {
        private boolean control;
        private String totalAmount;
        private String availableAmount;
        private String unit;
    }

    @Data
    public static class AttachmentSummary {
        private String status;
        private int passed;
        private int failed;
        private int waived;
        private int pending;
        private int total;
    }

    @Data
    public static class AllowedAction {
        private String code;
        private String label;
        private boolean enabled;
        private String reasonCode;
    }

    @Data
    public static class BlockingReason {
        private String code;
        private String field;
        private String message;
    }
}
