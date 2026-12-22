package com.target.ufs.product.featureconfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public final class SchemaRegistry {

    private SchemaRegistry() {
    }

    private static final String CREATE = "create";
    private static final String SET_INFO = "biz";

    private static final String M1 = "M1 发行与募集";
    private static final String M2 = "M2 利率、计息与支取";
    private static final String M3 = "M3 费用与客户适当性";
    private static final String M4 = "M4 文档、合规与报备";
    private static final String M5 = "M5 会计、估值与清算";
    private static final String M6 = "M6 运营展示与联系人";
    private static final String M7_CD = "M7 大额存单专属";
    private static final String M7_STRUCT = "M7 结构性存款专属";
    private static final String M7_TIME = "M7 定期存款专属";
    private static final String M7_CURRENT = "M7 活期存款专属";
    private static final String M7_CALL = "M7 通知存款专属";
    private static final String M7_AGREEMENT = "M7 协议存款专属";

    private static final Map<String, ProductFieldConfig> BY_KEY = new ConcurrentHashMap<>();
    private static final List<ProductFieldConfig> ALL = loadStatic();

    private static List<ProductFieldConfig> loadStatic() {
        List<ProductFieldConfig> list = new ArrayList<>();

        list.add(readonly("productCode", "产品代码", StepKeyEnum.STEP_1_IDENTITY.getCode(), 1));
        list.add(text("productName", "产品名称", StepKeyEnum.STEP_1_IDENTITY.getCode(), 2, true));
        list.add(max(text("productShortName", "产品简称", StepKeyEnum.STEP_1_IDENTITY.getCode(), 3, false), 50));
        list.add(max(text("productNameEn", "产品英文名称", StepKeyEnum.STEP_1_IDENTITY.getCode(), 4, false), 100));
        list.add(sel("productType", "产品类型", StepKeyEnum.STEP_1_IDENTITY.getCode(), 5, true, "PRODUCT_TYPE").readOnly());
        list.add(sel("productSubType", "产品子类型", StepKeyEnum.STEP_1_IDENTITY.getCode(), 6, false, "PRODUCT_SUB_TYPE"));
        list.add(sel("currencyCode", "币种", StepKeyEnum.STEP_1_IDENTITY.getCode(), 7, true, "PRODUCT_CURRENCY"));
        list.add(sel("riskLevel", "产品风险等级", StepKeyEnum.STEP_1_IDENTITY.getCode(), 8, true, "PRODUCT_RISK_LEVEL"));

        ProductFieldConfig productStatus = sel("productStatus", "产品状态",
                StepKeyEnum.STEP_1_IDENTITY.getCode(), 9, false, "PRODUCT_STATUS").readOnly();
        productStatus.setDefaultValue("DRAFT");
        list.add(productStatus);

        list.add(multiSel("salesChannels", "销售渠道", StepKeyEnum.STEP_1_IDENTITY.getCode(), 10, false, "SALE_CHANNEL"));
        list.add(multiSel("salesRegion", "销售区域", StepKeyEnum.STEP_1_IDENTITY.getCode(), 11, false, "SALE_REGION"));

        ProductFieldConfig forIndividual = sel("forIndividual", "是否面向个人客户",
                StepKeyEnum.STEP_1_IDENTITY.getCode(), 12, false, "YES_NO");
        forIndividual.setDefaultValue("TRUE");
        list.add(forIndividual);

        ProductFieldConfig forInstitution = sel("forInstitution", "是否面向机构客户",
                StepKeyEnum.STEP_1_IDENTITY.getCode(), 13, false, "YES_NO");
        forInstitution.setDefaultValue("FALSE");
        list.add(forInstitution);

        list.add(date("raiseStartDate", "募集起始日", StepKeyEnum.STEP_2_CLASSIFICATION.getCode(), 14, true));
        list.add(date("raiseEndDate", "募集结束日", StepKeyEnum.STEP_2_CLASSIFICATION.getCode(), 15, true));
        list.add(date("valueDate", "起息日", StepKeyEnum.STEP_2_CLASSIFICATION.getCode(), 16, true));
        list.add(date("maturityDate", "到期日", StepKeyEnum.STEP_2_CLASSIFICATION.getCode(), 17, false));
        list.add(integer("termValue", "产品期限", StepKeyEnum.STEP_2_CLASSIFICATION.getCode(), 18, false));
        list.add(sel("termUnit", "期限单位", StepKeyEnum.STEP_2_CLASSIFICATION.getCode(), 19, false, "TERM_UNIT"));
        list.add(sel("isOpenEnded", "是否开放式产品", StepKeyEnum.STEP_2_CLASSIFICATION.getCode(), 20, false, "YES_NO"));
        list.add(sel("openFrequency", "开放频率", StepKeyEnum.STEP_2_CLASSIFICATION.getCode(), 21, false, "OPEN_FREQUENCY")
                .showWhen(condEq("isOpenEnded", "TRUE")));

        list.add(amount("minAmount", "起购金额", StepKeyEnum.STEP_3_SUITABILITY.getCode(), 22, true));
        list.add(amount("incrementAmount", "递增金额", StepKeyEnum.STEP_3_SUITABILITY.getCode(), 23, false));
        list.add(amount("individualSingleLimit", "个人客户单笔上限", StepKeyEnum.STEP_3_SUITABILITY.getCode(), 24, false)
                .showWhen(condEq("forIndividual", "TRUE")));
        list.add(amount("institutionSingleLimit", "机构客户单笔上限", StepKeyEnum.STEP_3_SUITABILITY.getCode(), 25, false)
                .showWhen(condEq("forInstitution", "TRUE")));
        list.add(amount("maxAmount", "产品总额度", StepKeyEnum.STEP_3_SUITABILITY.getCode(), 26, true));
        list.add(amount("dailyLimit", "单日累计限额", StepKeyEnum.STEP_3_SUITABILITY.getCode(), 27, false));
        list.add(amount("singleCustomerLimit", "单客户累计上限", StepKeyEnum.STEP_3_SUITABILITY.getCode(), 28, false));

        list.add(sel("rateType", "利率类型", StepKeyEnum.STEP_4_ISSUANCE.getCode(), 29, true, "RATE_TYPE"));
        list.add(percent("annualRate", "年化利率", StepKeyEnum.STEP_4_ISSUANCE.getCode(), 30, true)
                .showWhen(condEq("rateType", "FIXED")));
        list.add(percent("benchmarkRate", "基准利率", StepKeyEnum.STEP_4_ISSUANCE.getCode(), 31, true)
                .showWhen(condEq("rateType", "FLOAT")));
        list.add(sel("floatMethod", "浮动方式", StepKeyEnum.STEP_4_ISSUANCE.getCode(), 32, true, "FLOAT_METHOD")
                .showWhen(condEq("rateType", "FLOAT")));
        list.add(integer("floatValue", "浮动值", StepKeyEnum.STEP_4_ISSUANCE.getCode(), 33, true)
                .showWhen(condEq("rateType", "FLOAT")));
        list.add(sel("interestMethod", "计息方式", StepKeyEnum.STEP_4_ISSUANCE.getCode(), 34, false, "INTEREST_METHOD"));
        list.add(sel("paymentMethod", "付息方式", StepKeyEnum.STEP_4_ISSUANCE.getCode(), 35, false, "PAYMENT_METHOD"));
        list.add(sel("dayCountBasis", "计息基准", StepKeyEnum.STEP_4_ISSUANCE.getCode(), 36, false, "DAY_COUNT_BASIS"));

        list.add(sel("earlyWithdraw", "是否可提前支取", StepKeyEnum.STEP_5_COMPLIANCE.getCode(), 37, false, "YES_NO"));
        list.add(sel("earlyWithdrawInterestMethod", "提前支取计息方式",
                        StepKeyEnum.STEP_5_COMPLIANCE.getCode(), 38, true, "EARLY_WITHDRAW_INTEREST_METHOD")
                .showWhen(condEq("earlyWithdraw", "TRUE")));
        list.add(percent("agreedEarlyRate", "约定提前支取利率",
                        StepKeyEnum.STEP_5_COMPLIANCE.getCode(), 39, true)
                .showWhen(condEq("earlyWithdrawInterestMethod", "AGREED")));
        list.add(sel("canPledge", "是否可质押", StepKeyEnum.STEP_5_COMPLIANCE.getCode(), 40, false, "YES_NO"));
        list.add(sel("canTransfer", "是否可转让", StepKeyEnum.STEP_5_COMPLIANCE.getCode(), 41, false, "YES_NO"));
        list.add(sel("autoRenew", "是否自动续存", StepKeyEnum.STEP_5_COMPLIANCE.getCode(), 42, false, "YES_NO"));
        list.add(integer("autoRenewTimes", "自动续存次数", StepKeyEnum.STEP_5_COMPLIANCE.getCode(), 43, true)
                .showWhen(condEq("autoRenew", "TRUE")));

        String s5 = StepKeyEnum.STEP_5_COMPLIANCE.getCode();

        list.add(multiSel("issueTarget", "发行对象", s5, 44, true, "ISSUE_TARGET")
                .onlyFor("LARGE_CERTIFICATE"));
        list.add(sel("certificateForm", "存单凭证形式", s5, 45, true, "CERTIFICATE_FORM")
                .onlyFor("LARGE_CERTIFICATE", "FIXED_DEPOSIT"));
        list.add(amount("individualStartAmount", "个人认购起点金额", s5, 46, true)
                .showWhen(condContains("issueTarget", "INDIVIDUAL"))
                .onlyFor("LARGE_CERTIFICATE"));
        list.add(amount("institutionStartAmount", "机构认购起点金额", s5, 47, true)
                .showWhen(condContains("issueTarget", "INSTITUTION"))
                .onlyFor("LARGE_CERTIFICATE"));
        list.add(sel("transferPlatform", "转让平台", s5, 48, true, "TRANSFER_PLATFORM")
                .showWhen(condEq("canTransfer", "TRUE"))
                .onlyFor("LARGE_CERTIFICATE"));

        list.add(sel("linkedTargetType", "挂钩标的类型", s5, 49, true, "LINKED_TARGET_TYPE")
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(max(text("targetDetail", "标的明细", s5, 50, false), 100)
                .showWhen(condTruthy("linkedTargetType"))
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(sel("returnType", "收益类型", s5, 51, true, "RETURN_TYPE")
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(percent("minExpectedRate", "预期最低年化收益率", s5, 52, true)
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(percent("maxExpectedRate", "预期最高年化收益率", s5, 53, true)
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(sel("hasKnockOut", "是否设置敲出条件", s5, 54, false, "YES_NO")
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(integer("knockOutPrice", "敲出价格/阈值", s5, 55, true)
                .showWhen(condEq("hasKnockOut", "TRUE"))
                .onlyFor("STRUCTURED_DEPOSIT"));

        list.add(percent("rateFloatRatio", "利率上浮比例", s5, 56, false)
                .onlyFor("FIXED_DEPOSIT"));
        list.add(sel("tieredInterest", "是否靠档计息", s5, 57, false, "YES_NO")
                .onlyFor("FIXED_DEPOSIT"));

        list.add(sel("interestCycle", "结息周期", s5, 58, false, "INTEREST_CYCLE")
                .onlyFor("CURRENT_DEPOSIT"));
        list.add(sel("accountType", "账户类型", s5, 59, false, "ACCOUNT_TYPE")
                .onlyFor("CURRENT_DEPOSIT"));
        list.add(sel("allowOverdraft", "是否允许透支", s5, 60, false, "YES_NO")
                .onlyFor("CURRENT_DEPOSIT"));
        list.add(amount("overdraftLimit", "透支额度", s5, 61, false)
                .showWhen(condEq("allowOverdraft", "TRUE"))
                .onlyFor("CURRENT_DEPOSIT"));
        list.add(amount("minRetainAmount", "最低留存金额", s5, 62, false)
                .onlyFor("CURRENT_DEPOSIT"));

        list.add(sel("noticePeriod", "通知期限", s5, 63, true, "NOTICE_PERIOD")
                .onlyFor("CALL_DEPOSIT"));
        list.add(amount("minWithdrawAmount", "最低支取金额", s5, 64, false)
                .onlyFor("CALL_DEPOSIT"));
        list.add(multiSel("noticeChannels", "通知渠道", s5, 65, false, "NOTICE_CHANNEL")
                .onlyFor("CALL_DEPOSIT"));
        list.add(sel("autoTransferNotice", "是否自动转存通知存款", s5, 66, false, "YES_NO")
                .onlyFor("CALL_DEPOSIT"));

        list.add(max(text("agreementNo", "协议编号", s5, 67, true), 30)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(sel("agreementType", "协议类型", s5, 68, true, "AGREEMENT_TYPE")
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(date("agreementSignDate", "协议签订日期", s5, 69, false)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(max(text("counterpartyName", "协议对手方名称", s5, 70, false), 100)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(sel("settlementMethod", "结息方式", s5, 71, false, "SETTLEMENT_METHOD")
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(max(textarea("earlyWithdrawClause", "提前支取条款", s5, 72, false), 500)
                .onlyFor("AGREEMENT_DEPOSIT"));

        list.add(sel("issueMode", "发行方式", 101, false, "ISSUE_MODE")
                .fieldGroup(M1));
        list.add(amount("issueScaleLimit", "发行规模上限", SET_INFO, 102, false)
                .fieldGroup(M1));
        list.add(amount("singleCustPurchaseLimit", "单客户累计购买上限", SET_INFO, 103, false)
                .fieldGroup(M1));
        list.add(pattern(max(text("cancelDeadline", "认购撤单截止时间", SET_INFO, 104, false), 8),
                "^([01]\\d|2[0-3]):[0-5]\\d$", "格式应为 HH:mm")
                .fieldGroup(M1));
        list.add(date("subscribeConfirmDate", "认购确认日", SET_INFO, 105, false)
                .fieldGroup(M1));
        list.add(integer("subscribeConfirmTtl", "认购确认时效", SET_INFO, 106, false)
                .fieldGroup(M1));
        list.add(integer("fundArrivalTtl", "资金到账时效", SET_INFO, 107, false)
                .fieldGroup(M1));
        list.add(sel("allowReserve", "是否允许预约购买", SET_INFO, 108, false, "YES_NO")
                .fieldGroup(M1));
        list.add(date("reserveStartDate", "预约开始日", SET_INFO, 109, false)
                .showWhen(condEq("allowReserve", "TRUE"))
                .fieldGroup(M1));
        list.add(date("reserveEndDate", "预约结束日", SET_INFO, 110, false)
                .showWhen(condEq("allowReserve", "TRUE"))
                .fieldGroup(M1));
        list.add(sel("holidayPostpone", "是否节假日顺延", SET_INFO, 111, false, "YES_NO")
                .fieldGroup(M1));
        list.add(sel("holidayHandle", "节假日处理方式", SET_INFO, 112, false, "HOLIDAY_HANDLE")
                .showWhen(condEq("holidayPostpone", "TRUE"))
                .fieldGroup(M1));
        list.add(amount("minEstablishAmount", "最低成立金额", SET_INFO, 113, false)
                .fieldGroup(M1));
        list.add(max(textarea("establishCondition", "产品成立条件", SET_INFO, 114, false), 500)
                .fieldGroup(M1));
        list.add(max(textarea("terminateCondition", "产品终止条件", SET_INFO, 115, false), 500)
                .fieldGroup(M1));
        list.add(sel("issueCycleType", "发行周期类型", SET_INFO, 116, false, "ISSUE_CYCLE_TYPE")
                .fieldGroup(M1));
        list.add(integer("cyclePeriod", "循环发行周期", SET_INFO, 117, false)
                .showWhen(condNe("issueCycleType", "ONCE"))
                .fieldGroup(M1));
        list.add(sel("allowOverRaise", "是否允许超额募集", SET_INFO, 118, false, "YES_NO")
                .fieldGroup(M1));
        list.add(max(text("raiseAccount", "募集账户", SET_INFO, 119, false), 50)
                .fieldGroup(M1));
        list.add(sel("quotaControlMode", "额度控制方式", SET_INFO, 120, false, "QUOTA_CONTROL_MODE")
                .fieldGroup(M1));

        list.add(sel("rateAdjustMode", "利率调整方式", SET_INFO, 201, false, "RATE_ADJUST_MODE")
                .fieldGroup(M2));
        list.add(sel("repricingCycle", "重定价周期", SET_INFO, 202, false, "REPRICING_CYCLE")
                .showWhen(condEq("rateAdjustMode", "REPRICING"))
                .fieldGroup(M2));
        list.add(date("rateEffectiveDate", "利率生效日", SET_INFO, 203, false)
                .fieldGroup(M2));
        list.add(percent("overdueRate", "逾期支取利率", SET_INFO, 204, false)
                .fieldGroup(M2));
        list.add(max(text("interestFormula", "利息计算公式", SET_INFO, 205, false), 200)
                .fieldGroup(M2));
        list.add(amount("minInterestUnit", "最小计息单位", SET_INFO, 206, false)
                .fieldGroup(M2));
        list.add(sel("interestTax", "利息税费处理", SET_INFO, 207, false, "INTEREST_TAX")
                .fieldGroup(M2));
        list.add(multiSel("ratePublicChannels", "利率公示渠道", SET_INFO, 208, false, "RATE_PUBLIC_CHANNEL")
                .fieldGroup(M2));
        list.add(percent("floatFloor", "浮动区间下限", SET_INFO, 209, false)
                .showWhen(condEq("floatMethod", "RANGE"))
                .fieldGroup(M2));
        list.add(percent("floatCeil", "浮动区间上限", SET_INFO, 210, false)
                .showWhen(condEq("floatMethod", "RANGE"))
                .fieldGroup(M2));
        list.add(sel("partialWithdraw", "是否支持部分支取", SET_INFO, 211, false, "YES_NO")
                .fieldGroup(M2));
        list.add(amount("partialMinAmount", "部分支取最小金额", SET_INFO, 212, false)
                .showWhen(condEq("partialWithdraw", "TRUE"))
                .fieldGroup(M2));
        list.add(integer("partialMaxTimes", "部分支取次数上限", SET_INFO, 213, false)
                .showWhen(condEq("partialWithdraw", "TRUE"))
                .fieldGroup(M2));
        list.add(multiSel("withdrawChannels", "支取渠道", SET_INFO, 214, false, "WITHDRAW_CHANNEL")
                .fieldGroup(M2));
        list.add(sel("settleDay", "结息日", SET_INFO, 215, false, "SETTLE_DAY")
                .fieldGroup(M2));
        list.add(sel("compoundRule", "复利规则", SET_INFO, 216, false, "COMPOUND_RULE")
                .fieldGroup(M2));
        list.add(sel("valueRule", "起息规则", SET_INFO, 217, false, "VALUE_RULE")
                .fieldGroup(M2));

        list.add(sel("mgmtFee", "是否收取管理费", SET_INFO, 301, false, "YES_NO")
                .fieldGroup(M3));
        list.add(percent("mgmtFeeRate", "管理费率", SET_INFO, 302, false)
                .showWhen(condEq("mgmtFee", "TRUE"))
                .fieldGroup(M3));
        list.add(sel("mgmtFeeMode", "管理费收取方式", SET_INFO, 303, false, "FEE_MODE")
                .showWhen(condEq("mgmtFee", "TRUE"))
                .fieldGroup(M3));
        list.add(sel("salesFee", "是否收取销售服务费", SET_INFO, 304, false, "YES_NO")
                .fieldGroup(M3));
        list.add(percent("salesFeeRate", "销售服务费率", SET_INFO, 305, false)
                .showWhen(condEq("salesFee", "TRUE"))
                .fieldGroup(M3));
        list.add(sel("earlyFee", "是否收取提前支取手续费", SET_INFO, 306, false, "YES_NO")
                .fieldGroup(M3));
        list.add(amount("earlyFeeAmount", "提前支取手续费金额", SET_INFO, 307, false)
                .showWhen(condEq("earlyFee", "TRUE"))
                .fieldGroup(M3));
        list.add(sel("feeBase", "费用计提基数", SET_INFO, 308, false, "FEE_BASE")
                .fieldGroup(M3));
        list.add(max(textarea("otherFeeDesc", "其他费用说明", SET_INFO, 309, false), 500)
                .fieldGroup(M3));
        list.add(integer("ageMin", "客户年龄下限", SET_INFO, 310, false)
                .fieldGroup(M3));
        list.add(integer("ageMax", "客户年龄上限", SET_INFO, 311, false)
                .fieldGroup(M3));
        list.add(sel("needRiskEval", "是否需要风险测评", SET_INFO, 312, false, "YES_NO")
                .fieldGroup(M3));
        list.add(sel("riskEvalLevel", "风险测评等级要求", SET_INFO, 313, false, "RISK_EVAL_LEVEL")
                .showWhen(condEq("needRiskEval", "TRUE"))
                .fieldGroup(M3));
        list.add(sel("newCustomerOnly", "是否仅限新客户", SET_INFO, 314, false, "YES_NO")
                .fieldGroup(M3));
        list.add(multiSel("custLevelReq", "客户等级要求", SET_INFO, 315, false, "CUSTOMER_LEVEL")
                .fieldGroup(M3));
        list.add(sel("needFaceSign", "是否需要面签", SET_INFO, 316, false, "YES_NO")
                .fieldGroup(M3));
        list.add(sel("supportAgency", "是否支持代销", SET_INFO, 317, false, "YES_NO")
                .fieldGroup(M3));
        list.add(multiSel("agencyOrgs", "代销机构", SET_INFO, 318, false, "AGENCY_ORG")
                .showWhen(condEq("supportAgency", "TRUE"))
                .fieldGroup(M3));
        list.add(max(textarea("targetCustDesc", "目标客群描述", SET_INFO, 319, false), 500)
                .fieldGroup(M3));

        list.add(max(text("productVersion", "产品版本号", SET_INFO, 401, false), 20)
                .fieldGroup(M4));
        list.add(date("productEffectiveDate", "产品生效日期", SET_INFO, 402, false)
                .fieldGroup(M4));
        list.add(max(text("prospectusNo", "产品说明书编号", SET_INFO, 403, false), 50)
                .fieldGroup(M4));
        list.add(max(text("prospectusVersion", "说明书版本号", SET_INFO, 404, false), 20)
                .fieldGroup(M4));
        list.add(date("prospectusEffectiveDate", "说明书生效日期", SET_INFO, 405, false)
                .fieldGroup(M4));
        list.add(max(text("riskDisclosureNo", "风险揭示书编号", SET_INFO, 406, false), 50)
                .fieldGroup(M4));
        list.add(sel("supportEsign", "是否支持电子签约", SET_INFO, 407, false, "YES_NO")
                .fieldGroup(M4));
        list.add(sel("esignPlatform", "电子签约平台", SET_INFO, 408, false, "ESIGN_PLATFORM")
                .showWhen(condEq("supportEsign", "TRUE"))
                .fieldGroup(M4));
        list.add(sel("discFreq", "信息披露频率", SET_INFO, 409, false, "DISC_FREQ")
                .fieldGroup(M4));
        list.add(multiSel("discChannels", "信息披露渠道", SET_INFO, 410, false, "DISC_CHANNEL")
                .fieldGroup(M4));
        list.add(sel("needRegReport", "是否需监管报备", SET_INFO, 411, false, "YES_NO")
                .fieldGroup(M4));
        list.add(max(text("reportNo", "报备编号", SET_INFO, 412, false), 50)
                .showWhen(condEq("needRegReport", "TRUE"))
                .fieldGroup(M4));
        list.add(date("reportDate", "报备日期", SET_INFO, 413, false)
                .showWhen(condEq("needRegReport", "TRUE"))
                .fieldGroup(M4));
        list.add(sel("reportOrg", "报备机构", SET_INFO, 414, false, "REPORT_ORG")
                .showWhen(condEq("needRegReport", "TRUE"))
                .fieldGroup(M4));
        list.add(sel("riskReviewResult", "风险等级复核结果", SET_INFO, 415, false, "RISK_REVIEW_RESULT")
                .fieldGroup(M4));
        list.add(max(textarea("riskReviewBasis", "风险等级评定依据", SET_INFO, 416, false), 500)
                .fieldGroup(M4));
        list.add(max(textarea("stressTestResult", "压力测试结果", SET_INFO, 417, false), 500)
                .fieldGroup(M4));
        list.add(sel("involveDerivative", "是否涉及衍生品", SET_INFO, 418, false, "YES_NO")
                .fieldGroup(M4));
        list.add(max(text("approvalNo", "审批编号", SET_INFO, 419, false), 50)
                .fieldGroup(M4));
        list.add(max(textarea("complianceOpinion", "合规审核意见", SET_INFO, 420, false), 500)
                .fieldGroup(M4));
        list.add(sel("amlReq", "反洗钱要求", SET_INFO, 421, false, "AML_REQ")
                .fieldGroup(M4));
        list.add(sel("depositInsurance", "是否纳入存款保险", SET_INFO, 422, false, "YES_NO")
                .fieldGroup(M4));
        list.add(sel("limitControlRule", "限额管控规则", SET_INFO, 423, false, "LIMIT_CONTROL_RULE")
                .fieldGroup(M4));
        list.add(percent("warnThreshold", "预警阈值", SET_INFO, 424, false)
                .fieldGroup(M4));

        list.add(max(text("accountSubjectCode", "会计科目代码", SET_INFO, 501, false), 50)
                .fieldGroup(M5));
        list.add(max(text("accountingEntity", "核算主体", SET_INFO, 502, false), 100)
                .fieldGroup(M5));
        list.add(max(text("fundCollectAccount", "资金归集账户", SET_INFO, 503, false), 50)
                .fieldGroup(M5));
        list.add(max(text("bankOfDeposit", "开户行", SET_INFO, 504, false), 100)
                .fieldGroup(M5));
        list.add(sel("separateBook", "是否单独建账", SET_INFO, 505, false, "YES_NO")
                .fieldGroup(M5));
        list.add(sel("valuationMethod", "估值方式", SET_INFO, 506, false, "VALUATION_METHOD")
                .fieldGroup(M5));
        list.add(sel("valuationFreq", "估值频率", SET_INFO, 507, false, "VALUATION_FREQ")
                .showWhen(condNe("valuationMethod", "NONE"))
                .fieldGroup(M5));
        list.add(sel("shareBased", "是否份额化", SET_INFO, 508, false, "YES_NO")
                .fieldGroup(M5));
        list.add(amount4("initNav", "初始净值", SET_INFO, 509, false)
                .showWhen(condEq("shareBased", "TRUE"))
                .fieldGroup(M5));
        list.add(integer("navPrecision", "净值精度", SET_INFO, 510, false)
                .showWhen(condEq("shareBased", "TRUE"))
                .fieldGroup(M5));
        list.add(sel("incomeCarryMode", "收益结转方式", SET_INFO, 511, false, "INCOME_CARRY_MODE")
                .fieldGroup(M5));
        list.add(integer("liquidationCycle", "清算周期", SET_INFO, 512, false)
                .fieldGroup(M5));

        list.add(integer("displayOrder", "展示排序", SET_INFO, 601, false)
                .fieldGroup(M6));
        list.add(sel("recommend", "是否推荐产品", SET_INFO, 602, false, "YES_NO")
                .fieldGroup(M6));
        list.add(multiSel("recommendTags", "推荐标签", SET_INFO, 603, false, "RECOMMEND_TAG")
                .fieldGroup(M6));
        list.add(sel("productIcon", "产品图标", SET_INFO, 604, false, "PRODUCT_ICON")
                .fieldGroup(M6));
        list.add(max(textarea("highlights", "产品亮点", SET_INFO, 605, false), 500)
                .fieldGroup(M6));
        list.add(max(textarea("salesScript", "销售话术", SET_INFO, 606, false), 500)
                .fieldGroup(M6));
        list.add(max(textarea("faq", "常见问题", SET_INFO, 607, false), 500)
                .fieldGroup(M6));
        list.add(date("displayStart", "展示开始时间", SET_INFO, 608, false)
                .fieldGroup(M6));
        list.add(date("displayEnd", "展示结束时间", SET_INFO, 609, false)
                .fieldGroup(M6));
        list.add(sel("supportCombo", "是否支持组合购买", SET_INFO, 610, false, "YES_NO")
                .fieldGroup(M6));
        list.add(multiSel("comboCodes", "组合产品代码", SET_INFO, 611, false, "COMBO_PRODUCT")
                .showWhen(condEq("supportCombo", "TRUE"))
                .fieldGroup(M6));
        list.add(max(text("owner", "产品负责人", SET_INFO, 612, false), 30)
                .fieldGroup(M6));
        list.add(pattern(max(text("ownerMobile", "负责人手机号", SET_INFO, 613, false), 20),
                "^1[3-9]\\d{9}$", "手机号格式不正确")
                .fieldGroup(M6));
        list.add(pattern(max(text("ownerEmail", "负责人邮箱", SET_INFO, 614, false), 50),
                "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$", "邮箱格式不正确")
                .fieldGroup(M6));
        list.add(max(text("opsContact", "运营联系人", SET_INFO, 615, false), 30)
                .fieldGroup(M6));
        list.add(max(text("servicePhone", "客服电话", SET_INFO, 616, false), 20)
                .fieldGroup(M6));
        list.add(max(text("serviceTime", "服务时间", SET_INFO, 617, false), 100)
                .fieldGroup(M6));
        list.add(max(textarea("internalRemark", "内部备注", SET_INFO, 618, false), 500)
                .fieldGroup(M6));
        list.add(max(text("manager", "产品经理", SET_INFO, 619, false), 30)
                .fieldGroup(M6));
        list.add(pattern(max(text("managerPhone", "联系电话", SET_INFO, 620, false), 20),
                "^(1[3-9]\\d{9}|0\\d{2,3}-?\\d{7,8})$", "手机号或座机格式不正确")
                .fieldGroup(M6));
        list.add(sel("riskTemplate", "风险揭示书模板", SET_INFO, 621, false, "RISK_TEMPLATE")
                .fieldGroup(M6));
        list.add(sel("salesAgreementTemplate", "销售协议模板", SET_INFO, 622, false, "SALES_AGREEMENT_TEMPLATE")
                .fieldGroup(M6));
        list.add(max(textarea("productDescInfo", "产品说明", SET_INFO, 623, false), 500)
                .fieldGroup(M6));
        list.add(max(textarea("remark", "备注", SET_INFO, 624, false), 500)
                .fieldGroup(M6));

        list.add(max(textarea("bigTransferRule", "转让规则", SET_INFO, 701, false), 500)
                .showWhen(condEq("canTransfer", "TRUE"))
                .fieldGroup(M7_CD)
                .onlyFor("LARGE_CERTIFICATE"));
        list.add(amount("bigTransferMinUnit", "转让最小单位", SET_INFO, 702, false)
                .showWhen(condEq("canTransfer", "TRUE"))
                .fieldGroup(M7_CD)
                .onlyFor("LARGE_CERTIFICATE"));
        list.add(percent("bigTransferFeeRate", "转让手续费率", SET_INFO, 703, false)
                .showWhen(condEq("canTransfer", "TRUE"))
                .fieldGroup(M7_CD)
                .onlyFor("LARGE_CERTIFICATE"));
        list.add(sel("bigCrossBankTransfer", "是否支持跨行转让", SET_INFO, 704, false, "YES_NO")
                .showWhen(condEq("canTransfer", "TRUE"))
                .fieldGroup(M7_CD)
                .onlyFor("LARGE_CERTIFICATE"));
        list.add(sel("bigRedemptionMode", "兑付方式", SET_INFO, 705, false, "BIG_REDEMPTION_MODE")
                .fieldGroup(M7_CD)
                .onlyFor("LARGE_CERTIFICATE"));
        list.add(percent("bigPledgeRate", "质押率", SET_INFO, 706, false)
                .fieldGroup(M7_CD)
                .onlyFor("LARGE_CERTIFICATE"));
        list.add(max(text("bigIssueBatchNo", "发行批次号", SET_INFO, 707, false), 30)
                .fieldGroup(M7_CD)
                .onlyFor("LARGE_CERTIFICATE"));

        list.add(max(text("structContractCode", "挂钩合约代码", SET_INFO, 711, false), 50)
                .fieldGroup(M7_STRUCT)
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(date("structInitPriceDate", "期初价格确定日", SET_INFO, 712, false)
                .fieldGroup(M7_STRUCT)
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(amount4("structInitPrice", "期初价格", SET_INFO, 713, false)
                .fieldGroup(M7_STRUCT)
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(max(textarea("structObserveDates", "观察日列表", SET_INFO, 714, false), 500)
                .fieldGroup(M7_STRUCT)
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(max(textarea("structKnockIn", "敲入条件", SET_INFO, 715, false), 500)
                .fieldGroup(M7_STRUCT)
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(max(textarea("structKnockOut", "敲出条件", SET_INFO, 716, false), 500)
                .showWhen(condEq("hasKnockOut", "TRUE"))
                .fieldGroup(M7_STRUCT)
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(max(textarea("structReturnExample", "收益计算示例", SET_INFO, 717, false), 500)
                .fieldGroup(M7_STRUCT)
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(max(text("structDerivativeCounterparty", "衍生品交易对手", SET_INFO, 718, false), 100)
                .fieldGroup(M7_STRUCT)
                .onlyFor("STRUCTURED_DEPOSIT"));
        list.add(max(textarea("structScenario", "情景分析", SET_INFO, 719, false), 500)
                .fieldGroup(M7_STRUCT)
                .onlyFor("STRUCTURED_DEPOSIT"));

        list.add(max(text("timeCertRule", "存单凭证编号规则", SET_INFO, 721, false), 200)
                .fieldGroup(M7_TIME)
                .onlyFor("FIXED_DEPOSIT"));
        list.add(max(textarea("timeTierTable", "靠档计息档位表", SET_INFO, 722, false), 500)
                .showWhen(condEq("tieredInterest", "TRUE"))
                .fieldGroup(M7_TIME)
                .onlyFor("FIXED_DEPOSIT"));
        list.add(sel("timeCrossRegion", "是否支持异地支取", SET_INFO, 723, false, "YES_NO")
                .fieldGroup(M7_TIME)
                .onlyFor("FIXED_DEPOSIT"));
        list.add(sel("timeAutoTransferRule", "自动转存规则", SET_INFO, 724, false, "AUTO_TRANSFER_RULE")
                .fieldGroup(M7_TIME)
                .onlyFor("FIXED_DEPOSIT"));
        list.add(max(textarea("timeEarlyRule", "提前支取规则", SET_INFO, 725, false), 500)
                .fieldGroup(M7_TIME)
                .onlyFor("FIXED_DEPOSIT"));

        list.add(percent("currOverdraftRate", "透支利率", SET_INFO, 731, false)
                .showWhen(condEq("allowOverdraft", "TRUE"))
                .fieldGroup(M7_CURRENT)
                .onlyFor("CURRENT_DEPOSIT"));
        list.add(sel("currAutoWealth", "是否支持自动理财", SET_INFO, 732, false, "YES_NO")
                .fieldGroup(M7_CURRENT)
                .onlyFor("CURRENT_DEPOSIT"));
        list.add(max(textarea("currSettleRule", "结息规则", SET_INFO, 733, false), 500)
                .fieldGroup(M7_CURRENT)
                .onlyFor("CURRENT_DEPOSIT"));
        list.add(sel("currMinRetainHandle", "最低留存处理方式", SET_INFO, 734, false, "MIN_RETAIN_HANDLE")
                .fieldGroup(M7_CURRENT)
                .onlyFor("CURRENT_DEPOSIT"));

        list.add(multiSel("noticeWays", "通知方式", SET_INFO, 741, false, "NOTICE_WAY")
                .fieldGroup(M7_CALL)
                .onlyFor("CALL_DEPOSIT"));
        list.add(integer("noticeMinHours", "提前通知最短时限", SET_INFO, 742, false)
                .fieldGroup(M7_CALL)
                .onlyFor("CALL_DEPOSIT"));
        list.add(sel("noticeMissHandle", "未按通知支取处理方式", SET_INFO, 743, false, "NOTICE_MISS_HANDLE")
                .fieldGroup(M7_CALL)
                .onlyFor("CALL_DEPOSIT"));
        list.add(sel("noticeMultiTimes", "是否支持多次通知", SET_INFO, 744, false, "YES_NO")
                .fieldGroup(M7_CALL)
                .onlyFor("CALL_DEPOSIT"));
        list.add(max(textarea("noticeCancelRule", "通知撤销规则", SET_INFO, 745, false), 500)
                .fieldGroup(M7_CALL)
                .onlyFor("CALL_DEPOSIT"));
        list.add(sel("noticeArrivalTime", "支取到账时效", SET_INFO, 746, false, "NOTICE_ARRIVAL_TIME")
                .fieldGroup(M7_CALL)
                .onlyFor("CALL_DEPOSIT"));
        list.add(sel("noticeAutoTransferRule", "自动转存规则", SET_INFO, 747, false, "AUTO_TRANSFER_RULE")
                .showWhen(condEq("autoTransferNotice", "TRUE"))
                .fieldGroup(M7_CALL)
                .onlyFor("CALL_DEPOSIT"));

        list.add(sel("agreementSignMode", "协议签署方式", SET_INFO, 751, false, "AGREEMENT_SIGN_MODE")
                .fieldGroup(M7_AGREEMENT)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(date("agreementEffectiveDate", "协议生效日", SET_INFO, 752, false)
                .fieldGroup(M7_AGREEMENT)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(sel("agreementRenewable", "是否可续签", SET_INFO, 753, false, "YES_NO")
                .fieldGroup(M7_AGREEMENT)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(integer("agreementRenewTerm", "续签期限", SET_INFO, 754, false)
                .showWhen(condEq("agreementRenewable", "TRUE"))
                .fieldGroup(M7_AGREEMENT)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(max(textarea("agreementRateMode", "利率确定方式", SET_INFO, 755, false), 500)
                .fieldGroup(M7_AGREEMENT)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(max(textarea("agreementPenaltyRule", "违约罚息规则", SET_INFO, 756, false), 500)
                .fieldGroup(M7_AGREEMENT)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(sel("agreementGuaranteeMode", "担保方式", SET_INFO, 757, false, "AGREEMENT_GUARANTEE_MODE")
                .fieldGroup(M7_AGREEMENT)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(percent("agreementMarginRatio", "保证金比例", SET_INFO, 758, false)
                .showWhen(condEq("agreementGuaranteeMode", "MARGIN"))
                .fieldGroup(M7_AGREEMENT)
                .onlyFor("AGREEMENT_DEPOSIT"));
        list.add(max(text("agreementRegAccount", "监管账户信息", SET_INFO, 759, false), 50)
                .fieldGroup(M7_AGREEMENT)
                .onlyFor("AGREEMENT_DEPOSIT"));

        for (ProductFieldConfig c : list) {
            BY_KEY.put(c.getKey(), c);
        }
        return Collections.unmodifiableList(list);
    }

    public static List<ProductFieldConfig> all() {
        return ALL;
    }

    public static List<ProductFieldConfig> fieldsByProductType(String productType) {
        return ALL.stream()
                .filter(f -> {
                    List<String> types = f.getApplicableProductTypes();
                    if (types == null || types.isEmpty()) return true;
                    return productType != null && types.contains(productType);
                })
                .sorted(Comparator.comparing(ProductFieldConfig::getOrder))
                .collect(Collectors.toList());
    }

    public static List<ProductFieldConfig> fieldsByProductTypeAndSet(String productType, String setCode) {
        if (setCode == null) return Collections.emptyList();
        return fieldsByProductType(productType).stream()
                .filter(f -> setCode.equals(f.getGroup()))
                .collect(Collectors.toList());
    }

    public static List<ProductFieldConfig> fieldsByProductTypeAndStep(String productType, String stepKey) {
        if (stepKey == null) return Collections.emptyList();
        return fieldsByProductType(productType).stream()
                .filter(f -> stepKey.equals(f.getGroup()))
                .filter(f -> "create".equals(f.getPhase()))
                .collect(Collectors.toList());
    }

    public static List<ProductFieldConfig> infoFieldsByProductType(String productType) {
        return fieldsByProductTypeAndSet(productType, SET_INFO);
    }

    public static Set<String> infoFieldKeysByProductType(String productType) {
        return infoFieldsByProductType(productType).stream()
                .map(ProductFieldConfig::getKey)
                .collect(Collectors.toSet());
    }

    public static ProductFieldConfig fieldByKey(String key) {
        return key == null ? null : BY_KEY.get(key);
    }

    public static ProductFieldConfig fieldByKey(String productType, String key) {
        return fieldByKey(key);
    }

    public static Set<String> whitelistByProductType(String productType) {
        return fieldsByProductType(productType).stream()
                .map(ProductFieldConfig::getKey)
                .collect(Collectors.toSet());
    }

    private static ProductFieldConfig base(String key, String label, String type, String group,
                                           int order, boolean required) {
        ProductFieldConfig c = new ProductFieldConfig();
        c.setKey(key);
        c.setLabel(label);
        c.setType(type);
        c.setGroup(group);
        c.setOrder(order);
        c.setRequired(required);
        c.setPhase(CREATE);
        return c;
    }

    private static ProductFieldConfig text(String key, String label, String group, int order, boolean required) {
        return base(key, label, FieldTypeEnum.TEXT.getCode(), group, order, required);
    }

    private static ProductFieldConfig textarea(String key, String label, String group, int order, boolean required) {
        return base(key, label, FieldTypeEnum.TEXTAREA.getCode(), group, order, required);
    }

    private static ProductFieldConfig amount(String key, String label, String group, int order, boolean required) {
        ProductFieldConfig c = base(key, label, FieldTypeEnum.AMOUNT.getCode(), group, order, required);
        c.setPrecision(2);
        return c;
    }

    private static ProductFieldConfig amount4(String key, String label, String group, int order, boolean required) {
        ProductFieldConfig c = base(key, label, FieldTypeEnum.AMOUNT.getCode(), group, order, required);
        c.setPrecision(4);
        return c;
    }

    private static ProductFieldConfig percent(String key, String label, String group, int order, boolean required) {
        ProductFieldConfig c = base(key, label, FieldTypeEnum.PERCENT.getCode(), group, order, required);
        c.setPrecision(4);
        return c;
    }

    private static ProductFieldConfig integer(String key, String label, String group, int order, boolean required) {
        ProductFieldConfig c = base(key, label, FieldTypeEnum.INTEGER.getCode(), group, order, required);
        c.setPrecision(0);
        return c;
    }

    private static ProductFieldConfig date(String key, String label, String group, int order, boolean required) {
        return base(key, label, FieldTypeEnum.DATE.getCode(), group, order, required);
    }

    private static ProductFieldConfig sel(String key, String label, int order, boolean required, String dictCode) {
        return sel(key, label, SET_INFO, order, required, dictCode);
    }

    private static ProductFieldConfig sel(String key, String label, String group, int order, boolean required,
                                          String dictCode) {
        ProductFieldConfig c = base(key, label, FieldTypeEnum.SELECT.getCode(), group, order, required);
        c.setDictCode(dictCode);
        return c;
    }

    private static ProductFieldConfig multiSel(String key, String label, String group, int order, boolean required,
                                               String dictCode) {
        ProductFieldConfig c = base(key, label, FieldTypeEnum.MULTI_SELECT.getCode(), group, order, required);
        c.setDictCode(dictCode);
        return c;
    }

    private static ProductFieldConfig readonly(String key, String label, String group, int order) {
        ProductFieldConfig c = base(key, label, FieldTypeEnum.READONLY.getCode(), group, order, false);
        c.setReadOnlyOnUpdate(true);
        return c;
    }

    private static ProductFieldConfig max(ProductFieldConfig c, int maxLength) {
        FieldRule r = new FieldRule();
        r.setMaxLength(maxLength);
        r.setMessage(c.getLabel() + "最多 " + maxLength + " 个字符");
        c.setRules(List.of(r));
        return c;
    }

    private static ProductFieldConfig pattern(ProductFieldConfig c, String regex, String message) {
        FieldRule r = new FieldRule();
        r.setPattern(regex);
        r.setMessage(message);
        c.setRules(List.of(r));
        return c;
    }

    private static ConditionGroup condEq(String field, String value) {
        return single(field, "eq", value);
    }

    private static ConditionGroup condNe(String field, String value) {
        return single(field, "ne", value);
    }

    private static ConditionGroup condTruthy(String field) {
        return single(field, "truthy", null);
    }

    private static ConditionGroup condContains(String field, String value) {
        return single(field, "contains", value);
    }

    private static ConditionGroup single(String field, String op, Object value) {
        Condition c = new Condition();
        c.setField(field);
        c.setOp(op);
        c.setValue(value);
        ConditionGroup g = new ConditionGroup();
        g.setLogic("AND");
        g.setConditions(List.of(c));
        return g;
    }
}
