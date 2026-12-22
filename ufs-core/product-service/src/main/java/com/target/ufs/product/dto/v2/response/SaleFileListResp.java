package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * GET /v2/products/{id}/sale-files 响应（契约 §2.7）。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SaleFileListResp {

    private Summary summary;
    private List<Item> items;

    @Data
    public static class Summary {
        private String status;
        private int total;
        private int passed;
        private int failed;
        private int waived;
        private int pending;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Item {
        private String itemCode;
        private String itemName;
        private Integer seqNo;
        private boolean required;
        private String sourceMode;
        private String ruleSource;
        private String ruleVersion;
        private String templateId;
        private String templateVersion;
        private String fileId;
        private Integer fileVersion;
        private String genStatus;
        private String verifyStatus;
        private String waiverReason;
        private String approvalRef;
        private String reviewer;
        private String reviewTime;
        private List<Action> allowedActions;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Action {
        private String code;
        private String label;
        private boolean enabled;
        private String reasonCode;
    }
}
