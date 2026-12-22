package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * GET /v2/products/{id}/wizard-state 响应（契约 §2.11）。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WizardStateResp {

    private String productId;
    private Integer currentStep;
    private List<Step> steps;
    private String draftSavedAt;
    private Integer version;
    private List<Action> allowedActions;

    @Data
    public static class Step {
        private Integer step;
        private String code;
        private String label;
        private String status;
        private int errorCount;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Action {
        private String code;
        private boolean enabled;
        private String reasonCode;
    }
}
