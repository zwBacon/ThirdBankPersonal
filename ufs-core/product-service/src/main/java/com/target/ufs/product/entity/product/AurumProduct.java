package com.target.ufs.product.entity.product;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品主表 Entity（v2.0.0 重构）。
 *
 * <p><b>来源</b>：DATABASE_SPEC v1.0.2 §2 / SCHEMA_FULL.sql v1.0.2 阶段 3。</p>
 * <p><b>字段总数</b>：38（id + 31 业务 + 审计 4 + deleted_flag + version）。</p>
 * <p><b>业务字段</b>：31。</p>
 *
 * <p><b>v2.0.0 重构说明</b>（旧 76 业务字段 → 31 业务字段）：</p>
 * <ul>
 *   <li><b>保留 26 字段</b>（MIGRATION_PLAN v2.0.1 §A.3.2 直迁 #1~#8 / #17~#21 / #40 / #55~#58 / #61 / #71~#73）</li>
 *   <li><b>v1.0.2 P0-4 新增 8 字段</b>（营销 5 + 流程 3）：summary / detail_text / hero_image_url / is_hot / is_recommended / template_id / template_name / approval_flow_code</li>
 *   <li><b>数据权限 2 字段</b>：owner_org_code / owner_dept_code（FEATURE_CONFIG_CONTRACT §5 ①）</li>
 *   <li><b>新增日期 3 字段</b>：establish_date / value_date / maturity_date（MIGRATION_PLAN §A.3.4）</li>
 *   <li><b>下移 4 特性集</b>（见 {@code AurumProductFeature{Biz,Issuer,Compliance,Deposit}}）</li>
 *   <li><b>废弃 25 字段</b>（MIGRATION_PLAN §A.3.3：P0-4 裁决 9 + 无属性对应 16）</li>
 * </ul>
 *
 * <p><b>废弃字段说明</b>（代码引用已迁移）：</p>
 * <ul>
 *   <li>P0-4 裁决废弃：product_tags / slogan / pitch / detail_url / customer_level_min / customer_level_max /
 *       sales_volume（→ 聚合）/ holding_customers（→ 聚合）/ completeness_percent（→ 聚合）</li>
 *   <li>无属性对应：issue_org_id / value_date_rule / maturity_process / renew_rate /
 *       interest_base_days / interest_start_rule / interest_end_rule / precision_rule /
 *       age_min / age_max / min_holding_asset / is_new_customer_only / is_existing_customer_only /
 *       partial_withdraw_times / transfer_fee / transfer_limit</li>
 * </ul>
 *
 * <p><b>下移字段目标</b>：</p>
 * <ul>
 *   <li>feature_biz：is_agency_sale（直迁）/ min_hold_days_for_transfer（→ min_holding_period）</li>
 *   <li>feature_issuer：issue_org_name（→ issuer_name_cn）</li>
 *   <li>feature_compliance：compliance_officer_id / compliance_officer_name / risk_level_biz /
 *       require_double_review / regulatory_report_type / need_suitability_assessment /
 *       risk_statement / special_note（8 字段）</li>
 *   <li>feature_deposit：term_type（→ deposit_type）/ auto_renew_flag（→ is_auto_renew）/
 *       rate_type / base_rate（→ exec_rate）/ float_base（→ base_rate_type）/
 *       float_value（→ rate_float_ratio）/ interest_calc_mode / interest_pay_freq（→ interest_pay_cycle）/
 *       is_early_withdraw / early_withdraw_penalty / early_withdraw_penalty_rate（→ early_withdraw_penalty_ratio）/
 *       is_partial_withdraw / min_remaining_amount / is_transferable（13 字段）</li>
 * </ul>
 *
 * <p><b>索引</b>：{@code uk_aurum_product_code (product_code) WHERE deleted_flag='0'}。</p>
 */
@Data
@TableName("aurum_product")
public class AurumProduct implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /* ==================== 基础信息（7） ==================== */
    /** 产品代码（机构内唯一） */
    private String productCode;
    /** 产品中文全称 */
    private String productName;
    /** 产品中文简称 */
    private String productShortName;
    /** 产品英文全称 */
    private String productNameEn;
    /** 产品状态（9 态：DRAFT / PENDING_REVIEW / REVIEWED / PENDING_ISSUE / ISSUING / ON_SALE / SUSPENDED / OFF_SHELF / ARCHIVED） */
    private String productStatus;
    /** 产品大类（当前仅 DEPOSIT） */
    private String productCategory;
    /** 产品子类（6 态：FIXED_DEPOSIT / CURRENT_DEPOSIT / LARGE_CERTIFICATE / STRUCTURED_DEPOSIT / CALL_DEPOSIT / AGREEMENT_DEPOSIT） */
    private String productType;

        /** 适用币种（新建页准入值，SUIT_CURRENCY）；与 currencyCode 一致性由校验保证 */
    private String suitCurrency;
    /* ==================== 日期 / 期限 / 金额（8） ==================== */
    /** 产品成立日（yyyyMMdd） */
    private String establishDate;
    /** 产品起息日（yyyyMMdd） */
    private String valueDate;
    /** 产品到期日（yyyyMMdd） */
    private String maturityDate;
    /** 产品期限值 */
    private String termValue;
    /** 产品期限单位（D/W/M/Y） */
    private String termUnit;
    /** 基础币种（ISO 4217） */
    private String currencyCode;
    /** 最小起购/起存金额（2 位小数 String） */
    private String minAmount;
    /** 金额递增单位 */
    private String incrementAmount;
    /** 产品总额度/发行规模上限 */
    private String maxAmount;

    /* ==================== 地域 / 风险 / 准入（5） ==================== */
    /** 产品销售地域 */
    private String salesRegion;
    /** 产品风险等级 R1-R5 */
    private String riskLevel;
    /** 是否保本（TRUE/FALSE） */
    private String isCapitalGuaranteed;
    /** 适合客户最低风险承受等级（C1-C5） */
    private String minRiskAssessLevel;
    /** 客群定位 */
    private String customerSegment;

    /* ==================== v1.0.2 营销字段（5） ==================== */
    /** 产品摘要（maxLength=500） */
    private String summary;
    /** 产品详情文本（长文本） */
    private String detailText;
    /** 头图 URL */
    private String heroImageUrl;
    /** 是否热门（TRUE/FALSE） */
    private String isHot;
    /** 是否推荐（TRUE/FALSE） */
    private String isRecommended;

    /* ==================== v1.0.2 流程字段（3） ==================== */
    /** 来源模板 ID（后端自动写入，用户不可见） */
    private String templateId;
    /** 来源模板名称（后端自动写入，用户不可见） */
    private String templateName;
    /** 审批流编码（详情页可改；新建向导默认值） */
    private String approvalFlowCode;

    /* ==================== 数据权限（2，FEATURE_CONFIG_CONTRACT §5 ①） ==================== */
    /** 归属机构编码（数据权限，来自 X-User-Org-Code） */
    private String ownerOrgCode;
    /** 归属部门编码（数据权限） */
    private String ownerDeptCode;

    /* ==================== v2.1 三维状态（BACKEND_V2 §2.1） ==================== */
    /** 产品目录 ID（关联 aurum_product_catalog.id） */
    private String productCatalogId;
    /** 生命周期阶段（字典 LIFECYCLE_STAGE） */
    private String lifecycleStage;
    /** 审批状态（字典 APPROVAL_STATUS） */
    private String approvalStatus;
    /** 渠道状态（字典 CHANNEL_STATUS） */
    private String channelStatus;
    /** 当前阻断环节（中文，后端常量） */
    private String blockingNode;
    /** 最近业务操作时间 */
    private String lastOperatedAt;

    /* ==================== v2.2 产品中心改造（契约 §2.3 / §2.4） ==================== */
    /** 产品类型快照（研发准入时固化，后续变更不回溯） */
    private String productTypeSnapshot;
    /** 全局上架状态（字典 GLOBAL_LISTING_STATUS） */
    private String globalListingStatus;
    /** 销售状态（字典 SALES_STATUS） */
    private String salesStatus;
    /** 当前参数版本 ID（指向 aurum_product_param_version.id） */
    private String currentParamVersionId;
    /** 当前审批实例 ID（指向 aurum_approval_instance.instance_code） */
    private String currentApprovalId;
    /** 最近一次审批通过实例 ID */
    private String lastApprovedApprovalId;
    /** 额度控制开关（TRUE/FALSE）；FALSE 时 total_amount=0 且上架跳过额度校验 */
    private String quotaControl;
    /** 计划发行规模（申请值，非额度真源） */
    private String plannedIssueScale;

        /* ==================== v2.4 新建产品 62 字段（附件 3） ==================== */
    /** 产品描述（长文本） */
    private String productDesc;
    /** 产品标签（多选，英文逗号分隔） */
    private String productTags;
    /** 协办部门（多选） */
    private String coDept;
    /** 产品模板来源：空白新建 / 具体模板 */
    private String templateSource;
    /** 产品模板版本号（实例化时锁定） */
    private String templateVersion;

    /** 准入客户类型（多选） */
    private String admissionCustomerType;
    /** 准入客户子类型（多选） */
    private String admissionCustomerSubtype;
    /** 准入地域范围（多选） */
    private String admissionRegion;
    /** 准入渠道范围（多选） */
    private String admissionChannel;

    /** 存期档次范围（准入） */
    private String termTierRangeAdmission;
    /** 通知存款品种范围 */
    private String noticeTermRange;
    /** 认购起点口径 */
    private String subscriptionThresholdCaliber;
    /** 是否真结构 */
    private String isTrueStructure;
    /** 挂钩标的类别（准入） */
    private String underlyingCategoryAdmission;
    /** 协议存款适用对象子类型 */
    private String agreementObjectSubtype;
    /** 是否涉及外币 */
    private String involveForeignCurrency;
    /** 产品战略定位 */
    private String strategicPosition;

    /** 目标客群描述 */
    private String targetCustomerDesc;
    /** 是否允许未成年人 */
    private String allowMinor;
    /** 是否允许境外人士 */
    private String allowForeignPerson;
    /** 是否允许代理办理 */
    private String allowAgent;
    /** 销售适当性规则 */
    private String suitabilityRule;
    /** 是否设置销售冷静期 */
    private String setCoolingPeriod;
    /** 投资者适当性匹配规则 */
    private String investorSuitabilityMatchRule;
    /** 是否允许机构客户 */
    private String allowInstitution;
    /** 是否仅限受邀客户 */
    private String invitationOnly;
    /** 客户告知书类型（多选） */
    private String disclosureDocTypes;

    /** 是否滚动发行 */
    private String rollingIssue;
    /** 滚动周期 */
    private String rollingCycle;
    /** 是否多期限档次发行 */
    private String multiTermIssue;
    /** 文档模板匹配方式 */
    private String docTemplateMatchMode;
    /** 文档模板适用范围确认 */
    private String docTemplateScopeConfirm;
    /** 九大附件默认策略（准入级） */
    private String attachmentGenStrategy;
    /** 是否需要外部法律意见 */
    private String needExternalLegalOpinion;
    /** 是否需要产品测试报告 */
    private String needTestReport;
    /** 审批路由模板 */
    private String approvalRouteTemplate;
    /** 紧急程度 */
    private String urgency;

    /** 是否受存款保险保障 */
    private String depositInsurance;
    /** 产品风险等级（初判） */
    private String riskLevelPrelim;
    /** 反洗钱风险等级 */
    private String amlRiskLevel;
    /** 是否涉及衍生品 */
    private String involveDerivative;
    /** 是否跨境/外币关联 */
    private String crossBorderFx;
    /** 监管报备要求（多选） */
    private String regulatoryReporting;
    /** 合规审查意见摘要 */
    private String complianceOpinionSummary;

    /** 列表展示用：目录全路径名称（非表字段） */
    @TableField(exist = false)
    private String productCatalogName;

    /* ==================== v2.6 新建产品页字段（产品字段.md） ==================== */
    /** 产品子类型（PRODUCT_SUB_TYPE） */
    private String productSubType;
    /** 销售渠道（多选，逗号分隔） */
    private String salesChannels;
    /** 是否面向个人客户 */
    private String forIndividual;
    /** 是否面向机构客户 */
    private String forInstitution;
    /** 募集起始日 */
    private String raiseStartDate;
    /** 募集结束日 */
    private String raiseEndDate;
    /** 是否开放式产品 */
    private String isOpenEnded;
    /** 开放频率 */
    private String openFrequency;
    /** 个人客户单笔上限 */
    private String individualSingleLimit;
    /** 机构客户单笔上限 */
    private String institutionSingleLimit;
    /** 单日累计限额 */
    private String dailyLimit;
    /** 单客户累计上限 */
    private String singleCustomerLimit;
    /** 利率类型（RATE_TYPE） */
    private String rateType;
    /** 年化利率 */
    private String annualRate;
    /** 基准利率 */
    private String benchmarkRate;
    /** 浮动方式（FLOAT_METHOD） */
    private String floatMethod;
    /** 浮动值 */
    private String floatValue;
    /** 计息方式（INTEREST_METHOD） */
    private String interestMethod;
    /** 付息方式（PAYMENT_METHOD） */
    private String paymentMethod;
    /** 计息基准（DAY_COUNT_BASIS） */
    private String dayCountBasis;
    /** 是否可提前支取 */
    private String earlyWithdraw;
    /** 提前支取计息方式 */
    private String earlyWithdrawInterestMethod;
    /** 约定提前支取利率 */
    private String agreedEarlyRate;
    /** 是否可质押 */
    private String canPledge;
    /** 是否可转让 */
    private String canTransfer;
    /** 是否自动续存 */
    private String autoRenew;
    /** 自动续存次数 */
    private String autoRenewTimes;
    /** 发行对象（多选） */
    private String issueTarget;
    /** 存单凭证形式 */
    private String certificateForm;
    /** 个人认购起点金额 */
    private String individualStartAmount;
    /** 机构认购起点金额 */
    private String institutionStartAmount;
    /** 转让平台 */
    private String transferPlatform;
    /** 挂钩标的类型 */
    private String linkedTargetType;
    /** 标的明细 */
    private String targetDetail;
    /** 收益类型 */
    private String returnType;
    /** 预期最低年化收益率 */
    private String minExpectedRate;
    /** 预期最高年化收益率 */
    private String maxExpectedRate;
    /** 是否设置敲出条件 */
    private String hasKnockOut;
    /** 敲出价格/阈值 */
    private String knockOutPrice;
    /** 利率上浮比例 */
    private String rateFloatRatio;
    /** 是否靠档计息 */
    private String tieredInterest;
    /** 结息周期 */
    private String interestCycle;
    /** 账户类型 */
    private String accountType;
    /** 是否允许透支 */
    private String allowOverdraft;
    /** 透支额度 */
    private String overdraftLimit;
    /** 最低留存金额 */
    private String minRetainAmount;
    /** 通知期限 */
    private String noticePeriod;
    /** 最低支取金额 */
    private String minWithdrawAmount;
    /** 通知渠道（多选） */
    private String noticeChannels;
    /** 是否自动转存通知存款 */
    private String autoTransferNotice;
    /** 协议编号 */
    private String agreementNo;
    /** 协议类型 */
    private String agreementType;
    /** 协议签订日期 */
    private String agreementSignDate;
    /** 协议对手方名称 */
    private String counterpartyName;
    /** 结息方式 */
    private String settlementMethod;
    /** 提前支取条款 */
    private String earlyWithdrawClause;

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
