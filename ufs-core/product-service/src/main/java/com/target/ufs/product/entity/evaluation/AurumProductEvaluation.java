package com.target.ufs.product.entity.evaluation;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品后评价（aurum_product_evaluation）：目标达成/风险调整收益/客户反馈 → 继续/优化/退出。
 */
@Data
@TableName("aurum_product_evaluation")
public class AurumProductEvaluation implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String productId;
    private String evaluateVersion;
    private String evaluatePeriod;
    private String goalAchievementRate;
    private String riskAdjustedReturn;
    private String complaintRate;
    private String customerFeedbackScore;
    /** 字典 EVALUATION_CONCLUSION：CONTINUE / OPTIMIZE / EXIT */
    private String evaluationConclusion;
    private String evaluationSummary;
    /** NONE / OPTIMIZE / SUGGEST_EXIT */
    private String triggerAction;
    private String triggeredAt;

    @TableField(exist = false)
    private String productName;

    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @TableLogic(value = "0", delval = "1")
    private String deletedFlag;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}
