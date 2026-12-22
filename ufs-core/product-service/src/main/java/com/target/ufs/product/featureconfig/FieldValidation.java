package com.target.ufs.product.featureconfig;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 跨字段数值校验规则（FEATURE_CONFIG_CONTRACT v1.0.2 §3 FieldValidation）。
 *
 * <p>来源：{@code GET /products/field-validations}（API_CONTRACT v1.0.3 #20）。</p>
 * <p>{@code op} 值域：'gte'|'lte'|'gt'|'lt'|'neq'|'range'|'notOverlap'。</p>
 */
@Data
public class FieldValidation {

    /** 规则唯一 ID（如 RULE_MAX_GTE_MIN） */
    private String ruleId;

    /** 涉及的字段 key 列表（>=1） */
    private java.util.List<String> fields;

    /** 操作符 */
    private String op;

    /** 区间（op='range' 时生效） */
    private BigDecimal[] range;

    /** 校验失败文案 */
    private String message;
}
