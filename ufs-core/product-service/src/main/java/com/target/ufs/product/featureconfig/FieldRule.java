package com.target.ufs.product.featureconfig;

import lombok.Data;

/**
 * 字段级校验规则（FEATURE_CONFIG_CONTRACT v1.0.2 §2 FieldRule）。
 *
 * <p>{@code min} / {@code max} 用 String（支持 "10000.00" 精度），前端解析为数字比较。</p>
 */
@Data
public class FieldRule {

    /** 正则（可选） */
    private String pattern;

    /** 数值下限（可选，字符串数字） */
    private String min;

    /** 数值上限（可选，字符串数字） */
    private String max;

    /** 文本长度上限（可选） */
    private Integer maxLength;

    /** 校验失败文案 */
    private String message;
}
