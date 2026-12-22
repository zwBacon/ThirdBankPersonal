package com.target.ufs.product.entity.feature;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品存款特性集（v2.0.0 新增，1:1 关联主表）。
 *
 * <p>来源：DATABASE_SPEC v1.0.2 §6 / SCHEMA_FULL.sql v1.0.2 阶段 3。</p>
 * <p>字段数：55（id + product_id + 49 业务 + 4 审计 + deleted_flag + version）。</p>
 * <p>索引：{@code uk_aurum_feature_deposit_product (product_id) WHERE deleted_flag='0'}。</p>
 */
@Data
@TableName("aurum_product_feature_deposit")
public class AurumProductFeatureDeposit implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联主表 aurum_product.id */
    private String productId;

    /* ==================== 通用流动性（9） ==================== */
    private String isStructured;
    private String isEarlyWithdraw;
    private String earlyWithdrawPenalty;
    private String isTransferable;
    private String isPledgeable;
    private String isAutoRenew;
    private String derivativeTradePurpose;

    /* ==================== 存款特有（26） ==================== */
    private String depositType;
    private String depositTermVariety;
    private String rateType;
    private String execRate;
    private String rateFloatRatio;
    private String interestCalcMode;
    private String interestCalcFreq;
    private String interestPayMode;
    private String interestPayCycle;
    private String earlyWithdrawRule;
    private String earlyWithdrawPenaltyRatio;
    private String isPartialWithdraw;
    private String minRemainingAmount;
    private String renewTerm;
    private String renewRateType;
    private String noticePeriodDays;
    private String canIssueCertificate;
    private String cashWithdrawScope;
    private String isRegistered;
    private String certificateType;
    private String isReportable;
    private String dormantAccountRule;
    private String isLargeCertificate;
    private String largeCertTransferRule;
    private String structuredGuaranteeType;
    private String fxAccountType;

    /* ==================== 结构性存款（14） ==================== */
    private String underlyingType;
    private String underlyingCode;
    private String derivativeType;
    private String optionStructure;
    private String strikePrice;
    private String profitStructureDesc;
    private String guaranteedReturnRate;
    private String maxReturnRate;
    private String observationPeriod;
    private String hasNonExecutableCondition;
    private String derivativeNotional;
    private String derivativeCounterparty;
    private String hasKnockInOut;
    private String knockInOutConfig;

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
