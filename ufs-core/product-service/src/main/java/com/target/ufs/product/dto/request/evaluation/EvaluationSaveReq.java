package com.target.ufs.product.dto.request.evaluation;

import lombok.Data;

@Data
public class EvaluationSaveReq {

    private String productId;
    private String evaluateVersion;
    private String evaluatePeriod;
    private String goalAchievementRate;
    private String riskAdjustedReturn;
    private String complaintRate;
    private String customerFeedbackScore;
    /** CONTINUE / OPTIMIZE / EXIT */
    private String evaluationConclusion;
    private String evaluationSummary;
    private String triggerAction;
}
