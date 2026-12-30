package com.target.ydbank.product.support;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 字段定义校验规则解析器。
 * <p>
 * 依据 R-025：发行信息完整性由字段定义的必填清单与校验规则共同判定。
 * 说明书未定义 {@code validate_rule} 的书写格式，本实现约定为分号分隔的键值对：
 * {@code min=1;max=1000;minLength=2;maxLength=64;length=6;regex=^[A-Z]+$;enum=ACT/365,ACT/360}。
 * 未知键与语法错误的片段被忽略，不影响其余规则生效（见 docs/progress.md [待确认]）。
 */
public final class ValidateRuleParser {

    /** 规则分隔符 */
    private static final String RULE_SEPARATOR = ";";

    /** 键值分隔符 */
    private static final String KEY_VALUE_SEPARATOR = "=";

    private ValidateRuleParser() {
    }

    /**
     * 解析规则串为键值映射，键统一小写。
     */
    public static Map<String, String> parse(String validateRule) {
        Map<String, String> rules = new LinkedHashMap<>();
        if (validateRule == null || validateRule.isBlank()) {
            return rules;
        }
        for (String segment : validateRule.split(RULE_SEPARATOR)) {
            String item = segment.trim();
            if (item.isEmpty()) {
                continue;
            }
            int index = item.indexOf(KEY_VALUE_SEPARATOR);
            if (index <= 0 || index == item.length() - 1) {
                continue;
            }
            String key = item.substring(0, index).trim().toLowerCase(java.util.Locale.ROOT);
            String value = item.substring(index + 1).trim();
            if (!key.isEmpty() && !value.isEmpty()) {
                rules.put(key, value);
            }
        }
        return rules;
    }
}
