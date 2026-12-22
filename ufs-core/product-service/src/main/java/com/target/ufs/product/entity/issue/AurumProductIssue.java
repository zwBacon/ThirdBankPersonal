package com.target.ufs.product.entity.issue;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_issue")
public class AurumProductIssue {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String issueCode;
    private String issueName;
    private String productId;
    private String productName;
    private String productCode;
    private String issueMode;
    private String targetType;
    private String issueAmount;
    private String subscribedAmount;
    private String frozenAmount;
    private String rate;
    private String raiseStartDate;
    private String raiseEndDate;
    private String maturityDate;
    private String complianceStatus;
    private String complianceCheckedAt;
    private String issueStatus;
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

    /* S3：文档 3.9.2 出参要求 approverName / approvedAt */
    private String approverId;
    private String approverName;
    private String approvedAt;

    /* ==================== v2.2 期次生命周期（契约 §2.6） ==================== */
    /** 期次序号（同产品内递增） */
    private Integer issueSeq;
    /** 期次额度（成立后进入额度真源） */
    private String issueQuota;
    /** 绑定参数版本 */
    private String paramVersionId;
    /** 绑定附件版本 */
    private String fileVersionId;
    /** 成立条件（JSON 或文本） */
    private String establishCondition;
    /** RAISING / ESTABLISHED / IN_FORCE / FAILED / TERMINATED */
    private String issueLifecycleStatus;
    private String establishedAt;
    private String failedAt;
    private String failReason;
    private String terminatedAt;
}