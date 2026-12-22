package com.target.ufs.product.featureconfig;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 跨字段数值校验规则（PRODUCT_BACKEND v2.0.1 §3.9）。
 *
 * <p>来源：{@code GET /products/field-validations}（API_CONTRACT v1.0.3 #20）。</p>
 * <p>必须覆盖 FEATURE_CONFIG_CONTRACT v1.0.2 §3 的 5 条固定规则 + productType 扩展。</p>
 */
public final class FieldValidationProvider {

    private FieldValidationProvider() {}

    public static List<FieldValidation> build(String productType) {
        List<FieldValidation> rules = new ArrayList<>();

        // ========== 固定联动规则（产品字段.md） ==========
        rules.add(rule("RULE_MAX_GTE_MIN",
                List.of("maxAmount", "minAmount"),
                "gte", null,
                "产品总额度不能小于起购金额"));

        rules.add(rule("RULE_INCREMENT_LTE_MIN",
                List.of("incrementAmount", "minAmount"),
                "lte", null,
                "递增金额不能大于起购金额"));

        rules.add(rule("RULE_AGE_MAX_GTE_MIN",
                List.of("ageMax", "ageMin"),
                "gte", null,
                "客户年龄上限不能小于下限"));

        rules.add(rule("RULE_TERM_POSITIVE",
                List.of("termValue"),
                "gt", new BigDecimal[]{BigDecimal.ZERO, null},
                "产品期限必须大于 0"));

        rules.add(rule("RULE_FLOAT_VALUE_NON_NEGATIVE",
                List.of("floatValue"),
                "gte", new BigDecimal[]{BigDecimal.ZERO, null},
                "浮动值不能为负数"));

        rules.add(rule("RULE_RESERVE_DATE_ORDER",
                List.of("reserveEndDate", "reserveStartDate"),
                "gte", null,
                "预约结束日不能早于预约开始日"));

        rules.add(rule("RULE_DISPLAY_DATE_ORDER",
                List.of("displayEnd", "displayStart"),
                "gte", null,
                "展示结束时间不能早于展示开始时间"));

        rules.add(rule("RULE_FLOAT_RANGE_ORDER",
                List.of("floatCeil", "floatFloor"),
                "gte", null,
                "浮动区间上限不能低于下限"));

        // ========== productType 扩展 ==========
        if ("STRUCTURED_DEPOSIT".equals(productType)) {
            rules.add(rule("RULE_EXPECTED_RATE_ORDER",
                    List.of("maxExpectedRate", "minExpectedRate"),
                    "gte", null,
                    "预期最高年化收益率不能低于预期最低年化收益率"));
        }
        if ("LARGE_CERTIFICATE".equals(productType)) {
            rules.add(rule("RULE_CD_INDIVIDUAL_MIN",
                    List.of("individualStartAmount"),
                    "gte", new BigDecimal[]{new BigDecimal("200000"), null},
                    "个人认购起点金额不得低于 200000 元"));
        }
        if ("CALL_DEPOSIT".equals(productType)) {
            rules.add(rule("RULE_CALL_WITHDRAW_LTE_MIN",
                    List.of("minWithdrawAmount", "minAmount"),
                    "lte", null,
                    "最低支取金额不能大于起购金额"));
        }
        return rules;
    }

    private static FieldValidation rule(String ruleId, List<String> fields,
                                        String op, BigDecimal[] range, String message) {
        FieldValidation v = new FieldValidation();
        v.setRuleId(ruleId);
        v.setFields(fields);
        v.setOp(op);
        v.setRange(range);
        v.setMessage(message);
        return v;
    }
}
