package com.target.ufs.product.dto.request.product;

import com.target.ufs.product.entity.feature.AurumProductFeatureBiz;
import com.target.ufs.product.entity.feature.AurumProductFeatureCompliance;
import com.target.ufs.product.entity.feature.AurumProductFeatureDeposit;
import com.target.ufs.product.entity.feature.AurumProductFeatureIssuer;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 新增产品请求（v2.0.0 重构，文档 3.1.4 / API_CONTRACT v1.0.3 #6）。
 *
 * <p><b>v2.0.0 变更</b>：</p>
 * <ul>
 *   <li><b>移除废弃字段</b>（MIGRATION_PLAN v2.0.1 §A.3.3）：
 *       {@code issueOrgId}（#9 废弃）/ {@code issueOrgName}（→ feature_issuer）/
 *       {@code productTags}（P0-4 废弃）/ {@code termType}（→ feature_deposit.deposit_type）/
 *       {@code rateType}（→ feature_deposit）/ {@code baseRate}（→ feature_deposit.execRate）/
 *       {@code slogan}（P0-4 废弃）</li>
 *   <li><b>新增字段</b>：{@code establishDate} / {@code valueDate} / {@code maturityDate}
 *       （MIGRATION_PLAN §A.3.4）+ {@code minRiskAssessLevel}</li>
 *   <li><b>新增 4 特性集字段</b>：{@code biz} / {@code issuer} / {@code compliance} / {@code deposit}
 *       （PRODUCT_BACKEND v2.0.1 §11.1，允许部分缺失 P0-5）</li>
 * </ul>
 *
 * <p>金额字段统一用 String（FRONTEND_SPEC v1.2.3 §0.2 铁律）。</p>
 */
@Data
public class ProductCreateRequest {

    /* ==================== 标识（6） ==================== */
    @NotBlank(message = "产品编码不能为空")
    private String productCode;

    @NotBlank(message = "产品名称不能为空")
    private String productName;

    private String productShortName;
    private String productNameEn;
    private String productCategory;

    @NotBlank(message = "产品类型不能为空")
    private String productType;

    /** v2.1 产品目录（必填，须为启用叶子节点） */
    private String productCatalogId;

    /* ==================== 日期 / 期限 / 金额（10） ==================== */
    private String establishDate;
    private String valueDate;
    private String maturityDate;
    private String termValue;
    private String termUnit;
    private String currencyCode;
    private String salesRegion;
    private String customerSegment;

    @NotBlank(message = "起购金额不能为空")
    private String minAmount;

    private String maxAmount;
    private String incrementAmount;

    /* ==================== 风险 / 准入（3） ==================== */
    private String riskLevel;
    private String isCapitalGuaranteed;
    private String minRiskAssessLevel;

    /* ==================== v1.0.2 营销字段（5） ==================== */
    private String summary;
    private String detailText;
    private String heroImageUrl;
    private String isHot;
    private String isRecommended;

        /* ==================== v2.4 新建产品 62 字段 ==================== */
    private String productDesc;
    private String productTags;
        /** 适用币种（新建页字段 27.5，必填；与 currencyCode / involveForeignCurrency 联动校验） */
    private String suitCurrency;
    private String coDept;
    private String templateSource;
    private String templateVersion;

    private String admissionCustomerType;
    private String admissionCustomerSubtype;
    private String admissionRegion;
    private String admissionChannel;

    private String termTierRangeAdmission;
    private String noticeTermRange;
    private String subscriptionThresholdCaliber;
    private String isTrueStructure;
    private String underlyingCategoryAdmission;
    private String agreementObjectSubtype;
    private String involveForeignCurrency;
    private String strategicPosition;

    private String targetCustomerDesc;
    private String allowMinor;
    private String allowForeignPerson;
    private String allowAgent;
    private String suitabilityRule;
    private String setCoolingPeriod;
    private String investorSuitabilityMatchRule;
    private String allowInstitution;
    private String invitationOnly;
    private String disclosureDocTypes;

    private String rollingIssue;
    private String rollingCycle;
    private String multiTermIssue;
    private String docTemplateMatchMode;
    private String docTemplateScopeConfirm;
    private String attachmentGenStrategy;
    private String needExternalLegalOpinion;
    private String needTestReport;
    private String approvalRouteTemplate;
    private String urgency;

    private String depositInsurance;
    private String riskLevelPrelim;
    private String amlRiskLevel;
    private String involveDerivative;
    private String crossBorderFx;
    private String regulatoryReporting;
    private String complianceOpinionSummary;

    /** 手动指定文档模板（附件 3 字段 44a） */
    private String manualDocTemplateId;
    /** 计划发行规模（准入预估） */
    private String plannedIssueScale;
    /** 是否额度控制 */
    private String quotaControl;

    /* ==================== v1.0.2 流程字段（1） ==================== */
    private String approvalFlowCode;

    /* ==================== v1.0.1 模板归属（1，模板实例化写入，用户不填） ==================== */
    private String templateId;

    /* ==================== v2.0.0 新增：4 特性集（允许部分缺失，P0-5） ==================== */
    private AurumProductFeatureBiz biz;
    private AurumProductFeatureIssuer issuer;
    private AurumProductFeatureCompliance compliance;
    private AurumProductFeatureDeposit deposit;

    /* ==================== v2.6 新建产品页字段（产品字段.md） ==================== */
    private String productSubType;
    private String salesChannels;
    private String forIndividual;
    private String forInstitution;
    private String raiseStartDate;
    private String raiseEndDate;
    private String isOpenEnded;
    private String openFrequency;
    private String individualSingleLimit;
    private String institutionSingleLimit;
    private String dailyLimit;
    private String singleCustomerLimit;
    private String rateType;
    private String annualRate;
    private String benchmarkRate;
    private String floatMethod;
    private String floatValue;
    private String interestMethod;
    private String paymentMethod;
    private String dayCountBasis;
    private String earlyWithdraw;
    private String earlyWithdrawInterestMethod;
    private String agreedEarlyRate;
    private String canPledge;
    private String canTransfer;
    private String autoRenew;
    private String autoRenewTimes;
    private String issueTarget;
    private String certificateForm;
    private String individualStartAmount;
    private String institutionStartAmount;
    private String transferPlatform;
    private String linkedTargetType;
    private String targetDetail;
    private String returnType;
    private String minExpectedRate;
    private String maxExpectedRate;
    private String hasKnockOut;
    private String knockOutPrice;
    private String rateFloatRatio;
    private String tieredInterest;
    private String interestCycle;
    private String accountType;
    private String allowOverdraft;
    private String overdraftLimit;
    private String minRetainAmount;
    private String noticePeriod;
    private String minWithdrawAmount;
    private String noticeChannels;
    private String autoTransferNotice;
    private String agreementNo;
    private String agreementType;
    private String agreementSignDate;
    private String counterpartyName;
    private String settlementMethod;
    private String earlyWithdrawClause;
}
