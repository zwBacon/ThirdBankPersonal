package com.target.ufs.product.entity.feature;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品业务特性集（v2.0.0 新增，1:1 关联主表）。
 *
 * <p>来源：DATABASE_SPEC v1.0.2 §3 / SCHEMA_FULL.sql v1.0.2 阶段 3。</p>
 * <p>字段数：52（id + product_id + 44 业务 + 4 审计 + deleted_flag + version）。</p>
 * <p>索引：{@code uk_aurum_feature_biz_product (product_id) WHERE deleted_flag='0'}。</p>
 */
@Data
@TableName("aurum_product_feature_biz")
public class AurumProductFeatureBiz implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联主表 aurum_product.id（String，跨表无强外键） */
    private String productId;

    /* ==================== 44 业务字段 ==================== */
    private String productShortNameEn;
    private String productAlias;
    private String productLevel;
    private String productSerialNo;
    private String devDepartment;
    private String minHoldingPeriod;
    private String raiseStartDate;
    private String raiseEndDate;
    private String statusEffectiveDate;
    private String earlyTerminationParty;
    private String supportedCurrencies;
    private String maxPerCustomer;
    private String saleChannels;
    private String serviceChannels;
    private String serviceRegion;
    private String saleTimeRule;
    private String onlineSignSupported;
    private String isAgencySale;
    private String pricingMode;
    private String baseRateType;
    private String managementFeeRate;
    private String custodyFeeRate;
    private String salesServiceFeeRate;
    private String subscriptionFeeRate;
    private String redemptionFeeRate;
    private String excessPerformanceFee;
    private String feeCalcBase;
    private String feeChargeTiming;
    private String hasEarlyTerminationFee;
    private String otherOneTimeFee;
    private String openFrequency;
    private String subscriptionConfirmTtl;
    private String redemptionArrivalTtl;
    private String largeRedemptionRule;
    private String supportSip;
    private String trailReferralRule;
    private String statementGenerationFlag;
    private String notificationTemplateId;
    private String contractTemplateId;
    private String prospectusVersion;
    private String maturityLimit;
    private String subscriptionRedemptionArrangement;
    private String raiseMode;
    private String salesRegionExtended;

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
