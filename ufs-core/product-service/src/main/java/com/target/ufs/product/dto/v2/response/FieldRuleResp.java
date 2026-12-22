package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * T03：字段规则响应（契约 §2.6）。
 *
 * <p>规则来源 {@code aurum_field_rule_config}；展示增强字段来自 {@code ext_json}。</p>
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FieldRuleResp {

    private String productType;
    private int total;
    private List<Rule> rules;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Rule {

        private String fieldCode;
        private String fieldName;
        /** STRING / NUMBER / DECIMAL / DATE / ENUM / BOOLEAN / OBJECT / ARRAY */
        private String fieldType;
        /** 所属步骤 */
        private String step;
        @JsonProperty("isCommon")
        private Boolean isCommon;
        private Boolean visible;
        private Boolean required;
        private Boolean readonly;
        private String defaultValue;
        /** DEFAULT_VALUE_SOURCE 字典值，后端原样透传 */
        private String defaultSource;
        private String dictType;
        private String errorCode;
        private String errorMessage;
        private Integer order;
        /** 字典选项（dictType 命中时返回） */
        private List<DictOption> options;
        /** 跨字段规则（ext_json.crossRules 原样透传） */
        private Object crossRules;

        /* 原始规则 JSON：条件规则由前端求值，后端只透传 */
        private String visibleRule;
        private String requiredRule;
        private String readonlyRule;
        private String validateRule;
        private String permissionRule;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DictOption {
        private String code;
        private String label;
        private String value;
        private String theme;
        private String extra;
    }
}
