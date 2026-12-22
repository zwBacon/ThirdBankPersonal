package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.dto.v2.response.WizardStateResp;
import com.target.ufs.product.entity.config.FieldRuleConfig;
import com.target.ufs.product.entity.param.AurumProductParam;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.config.FieldRuleConfigMapper;
import com.target.ufs.product.mapper.param.AurumProductParamMapper;
import com.target.ufs.product.service.v2.guard.GuardContext;
import com.target.ufs.product.service.v2.guard.GuardEvaluator;
import com.target.ufs.product.service.v2.guard.GuardRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * T10：向导状态（契约 §2.11）。
 *
 * <p>五步进度按字段规则 + 草稿值实时推导，不落步骤表；SAVE_DRAFT 仍走旧接口。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WizardStateService {

    /**
     * 五步定义：step 序号 / 前端码 / 中文 / 字段规则 step 码。
     */
    private static final String[][] STEPS = {
        {"1", "IDENTITY", "基础与分类信息", "STEP_1_IDENTITY"},
        {"2", "CLASSIFICATION", "发行与期限信息", "STEP_2_CLASSIFICATION"},
        {"3", "CUSTOMER_SUITABILITY", "金额与额度信息", "STEP_3_SUITABILITY"},
        {"4", "ISSUANCE_PREP", "利率与计息信息", "STEP_4_ISSUANCE"},
        {"5", "COMPLIANCE", "支取、续存与类型专属", "STEP_5_COMPLIANCE"}
    };

    private final ProductStateQueryService stateQueryService;
    private final FieldRuleConfigMapper fieldRuleConfigMapper;
    private final AurumProductParamMapper productParamMapper;
    private final GuardEvaluator guardEvaluator;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public WizardStateResp get(String productId) {
        AurumProduct p = stateQueryService.load(productId);
        Map<String, String> values = draftValues(p);
        List<FieldRuleConfig> configs = fieldRuleConfigMapper.selectList(
            Wrappers.<FieldRuleConfig>lambdaQuery()
                .eq(FieldRuleConfig::getProductType, stateQueryService.snapshotType(p))
                .eq(FieldRuleConfig::getStatus, "ENABLED"));

        Map<String, List<StepField>> byStep = new HashMap<>();
        for (FieldRuleConfig c : configs) {
            JsonNode ext = readJson(c.getExtJson());
            String step = textOf(ext, "step");
            if (step == null || step.isBlank()) {
                continue;
            }
            byStep.computeIfAbsent(step, k -> new ArrayList<>())
                .add(new StepField(c.getFieldCode(), requiredOf(c), hasValue(values, c.getFieldCode())));
        }

        List<WizardStateResp.Step> steps = new ArrayList<>();
        Integer firstUnfinished = null;
        for (String[] def : STEPS) {
            List<StepField> fields = byStep.getOrDefault(def[3], List.of());
            int errors = (int) fields.stream().filter(f -> f.required() && !f.hasValue()).count();
            boolean hasValue = fields.stream().anyMatch(StepField::hasValue);

            WizardStateResp.Step step = new WizardStateResp.Step();
            step.setStep(Integer.valueOf(def[0]));
            step.setCode(def[1]);
            step.setLabel(def[2]);
            step.setStatus(statusOf(errors, hasValue));
            step.setErrorCount(errors);
            steps.add(step);
            if (firstUnfinished == null && !"COMPLETED".equals(step.getStatus())) {
                firstUnfinished = step.getStep();
            }
        }
        int currentStep = firstUnfinished == null
            ? Integer.parseInt(STEPS[STEPS.length - 1][0]) : firstUnfinished;

        WizardStateResp resp = new WizardStateResp();
        resp.setProductId(p.getProductCode());
        resp.setCurrentStep(currentStep);
        resp.setSteps(steps);
        resp.setDraftSavedAt(p.getUpdatedAt());
        resp.setVersion(p.getVersion());
        resp.setAllowedActions(allowedActions(p));
        return resp;
    }

    // ==================== 纯函数 ====================

    public static String statusOf(int errorCount, boolean hasValue) {
        if (!hasValue) {
            return "NOT_STARTED";
        }
        return errorCount == 0 ? "COMPLETED" : "IN_PROGRESS";
    }

    // ==================== 动作 ====================

    private List<WizardStateResp.Action> allowedActions(AurumProduct p) {
        List<WizardStateResp.Action> list = new ArrayList<>();
        list.add(action("SAVE_DRAFT", true, null));

        GuardContext ctx = stateQueryService.buildContext(p);
        List<GuardRule.Violation> violations =
            guardEvaluator.evaluate(ProductActionCodeEnum.SUBMIT_RESEARCH_ADMISSION, ctx);
        list.add(action("SUBMIT_RESEARCH_ADMISSION", violations.isEmpty(),
            violations.isEmpty() ? null : violations.get(0).code()));
        return list;
    }

    private WizardStateResp.Action action(String code, boolean enabled, String reasonCode) {
        WizardStateResp.Action a = new WizardStateResp.Action();
        a.setCode(code);
        a.setEnabled(enabled);
        a.setReasonCode(reasonCode);
        return a;
    }

    // ==================== 草稿值 ====================

    /**
     * 草稿值 = 从 aurum_product 主表读取 62 字段。
     * <p>修复：原实现从 aurum_product_param 读，但 createProduct 不写 param，导致永远 NOT_STARTED。</p>
     */
    private Map<String, String> draftValues(AurumProduct p) {
        Map<String, String> values = new LinkedHashMap<>();
        // 主表 62 字段（key 用 SchemaRegistry 的 key，与 fieldByKey 匹配）
        putIfNotBlank(values, "productCode", p.getProductCode());
        putIfNotBlank(values, "productName", p.getProductName());
        putIfNotBlank(values, "productShortName", p.getProductShortName());
        putIfNotBlank(values, "productCategory", p.getProductCategory());
        putIfNotBlank(values, "productType", p.getProductType());
        putIfNotBlank(values, "productDesc", p.getProductDesc());
        putIfNotBlank(values, "productTags", p.getProductTags());
        putIfNotBlank(values, "coDept", p.getCoDept());
        putIfNotBlank(values, "templateSource", p.getTemplateSource());
        putIfNotBlank(values, "templateVersion", p.getTemplateVersion());
        putIfNotBlank(values, "admissionCustomerType", p.getAdmissionCustomerType());
        putIfNotBlank(values, "admissionCustomerSubtype", p.getAdmissionCustomerSubtype());
        putIfNotBlank(values, "admissionRegion", p.getAdmissionRegion());
        putIfNotBlank(values, "admissionChannel", p.getAdmissionChannel());
        putIfNotBlank(values, "termTierRangeAdmission", p.getTermTierRangeAdmission());
        putIfNotBlank(values, "noticeTermRange", p.getNoticeTermRange());
        putIfNotBlank(values, "subscriptionThresholdCaliber", p.getSubscriptionThresholdCaliber());
        putIfNotBlank(values, "isTrueStructure", p.getIsTrueStructure());
        putIfNotBlank(values, "underlyingCategoryAdmission", p.getUnderlyingCategoryAdmission());
        putIfNotBlank(values, "agreementObjectSubtype", p.getAgreementObjectSubtype());
        putIfNotBlank(values, "involveForeignCurrency", p.getInvolveForeignCurrency());
        putIfNotBlank(values, "strategicPosition", p.getStrategicPosition());
        putIfNotBlank(values, "minRiskAssessLevel", p.getMinRiskAssessLevel());
        putIfNotBlank(values, "targetCustomerDesc", p.getTargetCustomerDesc());
        putIfNotBlank(values, "allowMinor", p.getAllowMinor());
        putIfNotBlank(values, "allowForeignPerson", p.getAllowForeignPerson());
        putIfNotBlank(values, "allowAgent", p.getAllowAgent());
        putIfNotBlank(values, "suitabilityRule", p.getSuitabilityRule());
        putIfNotBlank(values, "setCoolingPeriod", p.getSetCoolingPeriod());
        putIfNotBlank(values, "investorSuitabilityMatchRule", p.getInvestorSuitabilityMatchRule());
        putIfNotBlank(values, "allowInstitution", p.getAllowInstitution());
        putIfNotBlank(values, "invitationOnly", p.getInvitationOnly());
        putIfNotBlank(values, "disclosureDocTypes", p.getDisclosureDocTypes());
        putIfNotBlank(values, "quotaControl", p.getQuotaControl());
        putIfNotBlank(values, "plannedIssueScale", p.getPlannedIssueScale());
        putIfNotBlank(values, "rollingIssue", p.getRollingIssue());
        putIfNotBlank(values, "rollingCycle", p.getRollingCycle());
        putIfNotBlank(values, "multiTermIssue", p.getMultiTermIssue());
        putIfNotBlank(values, "docTemplateMatchMode", p.getDocTemplateMatchMode());
        putIfNotBlank(values, "docTemplateScopeConfirm", p.getDocTemplateScopeConfirm());
        putIfNotBlank(values, "attachmentGenStrategy", p.getAttachmentGenStrategy());
        putIfNotBlank(values, "needExternalLegalOpinion", p.getNeedExternalLegalOpinion());
        putIfNotBlank(values, "needTestReport", p.getNeedTestReport());
        putIfNotBlank(values, "approvalRouteTemplate", p.getApprovalRouteTemplate());
        putIfNotBlank(values, "urgency", p.getUrgency());
        putIfNotBlank(values, "depositInsurance", p.getDepositInsurance());
        putIfNotBlank(values, "riskLevelPrelim", p.getRiskLevelPrelim());
        putIfNotBlank(values, "amlRiskLevel", p.getAmlRiskLevel());
        putIfNotBlank(values, "involveDerivative", p.getInvolveDerivative());
        putIfNotBlank(values, "crossBorderFx", p.getCrossBorderFx());
        putIfNotBlank(values, "regulatoryReporting", p.getRegulatoryReporting());
        putIfNotBlank(values, "complianceOpinionSummary", p.getComplianceOpinionSummary());
        // 保留原主表辅助字段
        putIfNotBlank(values, "currencyCode", p.getCurrencyCode());
        putIfNotBlank(values, "minAmount", p.getMinAmount());
        putIfNotBlank(values, "maxAmount", p.getMaxAmount());
        putIfNotBlank(values, "termValue", p.getTermValue());
        putIfNotBlank(values, "termUnit", p.getTermUnit());
        putIfNotBlank(values, "riskLevel", p.getRiskLevel());
        putIfNotBlank(values, "salesRegion", p.getSalesRegion());
        putIfNotBlank(values, "customerSegment", p.getCustomerSegment());
        putIfNotBlank(values, "isCapitalGuaranteed", p.getIsCapitalGuaranteed());
        putIfNotBlank(values, "summary", p.getSummary());
        putIfNotBlank(values, "approvalFlowCode", p.getApprovalFlowCode());
        return values;
    }

    private void putIfNotBlank(Map<String, String> map, String key, String value) {
        if (value != null && !value.isBlank()) map.put(key, value);
    }

    private boolean hasValue(Map<String, String> values, String fieldCode) {
        String v = values.get(fieldCode);
        return v != null && !v.isBlank();
    }

    // ==================== 规则解析 ====================

    private boolean requiredOf(FieldRuleConfig c) {
        JsonNode node = readJson(c.getRequiredRuleJson());
        if (node == null || node.isNull()) {
            return false;
        }
        if (node.isBoolean()) {
            return node.asBoolean();
        }
        if (node.isObject()) {
            JsonNode v = node.get("value");
            return v == null || !v.isBoolean() || v.asBoolean();
        }
        if (node.isTextual()) {
            return "true".equalsIgnoreCase(node.asText());
        }
        return false;
    }

    private JsonNode readJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            return null;
        }
    }

    private String textOf(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        JsonNode v = node.get(field);
        return v.isValueNode() ? v.asText() : null;
    }

    private record StepField(String fieldCode, boolean required, boolean hasValue) {
    }
}
