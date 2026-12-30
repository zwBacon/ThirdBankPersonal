package com.target.ydbank.product.enums;

import java.util.Locale;

/**
 * 字段数据类型，对应 prd_field_def.data_type。
 * <p>
 * DICT 表示取值来源于字典（plt_dict），须同时指定字典来源编码。
 */
public enum FieldDataType {

    /** 字符串 */
    STRING,

    /** 数值 */
    NUMBER,

    /** 金额，decimal(20,2) */
    AMOUNT,

    /** 利率，decimal(12,8) */
    RATE,

    /** 日期 */
    DATE,

    /** 布尔 */
    BOOLEAN,

    /** 字典 */
    DICT;

    /**
     * 规范化数据类型，非法值返回 null 由调用方判定。
     */
    public static FieldDataType parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
