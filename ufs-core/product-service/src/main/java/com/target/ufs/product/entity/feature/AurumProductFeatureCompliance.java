package com.target.ufs.product.entity.feature;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品合规风险特性集（v2.0.0 新增，1:1 关联主表）。
 *
 * <p>来源：DATABASE_SPEC v1.0.2 §5 / SCHEMA_FULL.sql v1.0.2 阶段 3。</p>
 * <p>字段数：41（id + product_id + 25 基础业务 + 8 v1.0.2 合规扩展 + 4 审计 + deleted_flag + version）。</p>
 * <p>索引：{@code uk_aurum_feature_compliance_product (product_id) WHERE deleted_flag='0'}。</p>
 */
@Data
@TableName("aurum_product_feature_compliance")
public class AurumProductFeatureCompliance implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联主表 aurum_product.id */
    private String productId;

    /* ==================== 25 基础业务字段 ==================== */
    private String isCashManagement;
    private String isNavBased;
    private String riskAssessDate;
    private String principalLossDesc;
    private String qualifiedInvestorScope;
    private String isPrivateBankOnly;
    private String accountingCategoryCode;
    private String glSlMappingRule;
    private String isOnBalanceSheet;
    private String currencyAccountingMode;
    private String disclosureFrequency;
    private String amlRiskLevel;
    private String isDepositInsurance;
    private String isWealthRegistration;
    private String productActiveFlag;
    private String investmentDirection;
    private String investmentScope;
    private String investmentRatioLimit;
    private String assetLiquidity;
    private String leverageInfo;
    private String structureComplexity;
    private String issuerCreditStatus;
    private String peerPerformance;
    private String historicalVolatility;
    private String riskRatingModelVersion;

    /* ==================== v1.0.2 P0-4 裁决新增 8 合规字段 ==================== */
    private String complianceOfficerId;
    private String complianceOfficerName;
    private String riskLevelBiz;
    private String requireDoubleReview;
    private String regulatoryReportType;
    private String needSuitabilityAssessment;
    private String riskStatement;
    private String specialNote;

    /* ==================== 审计字段 ==================== */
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
