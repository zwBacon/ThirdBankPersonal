package com.target.ydbank.product.support;

import com.target.ydbank.product.dto.IssueCompletenessVO;
import com.target.ydbank.product.dto.IssueIncompleteItemVO;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.enums.FieldDataType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 发行信息完整性校验引擎。
 * <p>
 * 依据 R-025：完整性由产品类型字段定义的必填清单与校验规则共同判定；未完成项逐项返回，
 * 供页面可视化展示（11.5）。校验规则语法见 {@link ValidateRuleParser}。
 */
@Component
public class IssueCompletenessEngine {

    /** 未完成原因：必填未填 */
    public static final String REASON_REQUIRED = "REQUIRED";

    /** 未完成原因：取值格式非法 */
    public static final String REASON_INVALID = "INVALID";

    /** 未完成原因：不满足校验规则 */
    public static final String REASON_RULE = "RULE";

    /**
     * 按字段定义与已保存取值判定完整性。
     *
     * @param defs   发行阶段字段定义
     * @param values 字段编码到取值的映射
     */
    public IssueCompletenessVO check(List<PrdFieldDef> defs, Map<String, String> values) {
        List<IssueIncompleteItemVO> items = new ArrayList<>();
        int total = 0;
        int completed = 0;
        for (PrdFieldDef def : defs) {
            if (!EnableStatus.ENABLED.name().equals(def.getStatus())) {
                continue;
            }
            total++;
            Violation violation = evaluate(def, ProductFieldSupport.normalize(values.get(def.getFieldCode())));
            if (violation == null) {
                completed++;
                continue;
            }
            IssueIncompleteItemVO item = new IssueIncompleteItemVO();
            item.setGroupName(def.getGroupName());
            item.setFieldCode(def.getFieldCode());
            item.setFieldName(def.getFieldName());
            item.setReason(violation.reason());
            item.setMessage(violation.message());
            items.add(item);
        }
        IssueCompletenessVO result = new IssueCompletenessVO();
        result.setTotalCount(total);
        result.setCompletedCount(completed);
        result.setItems(items);
        result.setComplete(items.isEmpty());
        return result;
    }

    /**
     * 单字段校验：返回 null 表示满足约束。
     */
    private Violation evaluate(PrdFieldDef def, String value) {
        if (value == null || value.isBlank()) {
            if (Integer.valueOf(1).equals(def.getRequiredFlag())) {
                return new Violation(REASON_REQUIRED, "必填字段未填写");
            }
            return null;
        }
        FieldDataType dataType = FieldDataType.parse(def.getDataType());
        BigDecimal number = null;
        if (dataType == FieldDataType.NUMBER || dataType == FieldDataType.AMOUNT
                || dataType == FieldDataType.RATE) {
            try {
                number = new BigDecimal(value);
            } catch (NumberFormatException ex) {
                return new Violation(REASON_INVALID, "取值必须为数值");
            }
        } else if (dataType == FieldDataType.DATE) {
            try {
                LocalDate.parse(value);
            } catch (DateTimeParseException ex) {
                return new Violation(REASON_INVALID, "取值必须为 yyyy-MM-dd 日期");
            }
        }
        Map<String, String> rules = ValidateRuleParser.parse(def.getValidateRule());
        Violation ruleViolation = evaluateRules(rules, value, number);
        if (ruleViolation != null) {
            return ruleViolation;
        }
        return null;
    }

    /**
     * 规则校验：min/max 数值区间、minLength/maxLength/length 长度、regex 格式、enum 枚举。
     */
    private Violation evaluateRules(Map<String, String> rules, String value, BigDecimal number) {
        if (number != null) {
            Violation range = compare(number, rules.get("min"), rules.get("max"));
            if (range != null) {
                return range;
            }
        }
        int length = value.length();
        Violation lengthViolation = compareLength(length, rules);
        if (lengthViolation != null) {
            return lengthViolation;
        }
        String regex = rules.get("regex");
        if (regex != null && !matches(regex, value)) {
            return new Violation(REASON_RULE, "取值不符合格式要求");
        }
        String enumValues = rules.get("enum");
        if (enumValues != null && !containsEnum(enumValues, value)) {
            return new Violation(REASON_RULE, "取值必须为 " + enumValues);
        }
        return null;
    }

    private Violation compare(BigDecimal number, String min, String max) {
        try {
            if (min != null && number.compareTo(new BigDecimal(min)) < 0) {
                return new Violation(REASON_RULE, "取值不能小于 " + min);
            }
            if (max != null && number.compareTo(new BigDecimal(max)) > 0) {
                return new Violation(REASON_RULE, "取值不能大于 " + max);
            }
        } catch (NumberFormatException ex) {
            // 规则配置非法时忽略该规则，不阻断业务填写
            return null;
        }
        return null;
    }

    private Violation compareLength(int length, Map<String, String> rules) {
        try {
            String lengthValue = rules.get("length");
            if (lengthValue != null && length != Integer.parseInt(lengthValue)) {
                return new Violation(REASON_RULE, "长度必须为 " + lengthValue);
            }
            String minLength = rules.get("minlength");
            if (minLength != null && length < Integer.parseInt(minLength)) {
                return new Violation(REASON_RULE, "长度不能小于 " + minLength);
            }
            String maxLength = rules.get("maxlength");
            if (maxLength != null && length > Integer.parseInt(maxLength)) {
                return new Violation(REASON_RULE, "长度不能大于 " + maxLength);
            }
        } catch (NumberFormatException ex) {
            return null;
        }
        return null;
    }

    private boolean matches(String regex, String value) {
        try {
            return value.matches(regex);
        } catch (RuntimeException ex) {
            // 正则表达式配置非法时忽略该规则
            return true;
        }
    }

    private boolean containsEnum(String enumValues, String value) {
        for (String item : enumValues.split(",")) {
            if (item.trim().toLowerCase(Locale.ROOT).equals(value.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 字段校验未通过原因。
     */
    private record Violation(String reason, String message) {
    }
}
