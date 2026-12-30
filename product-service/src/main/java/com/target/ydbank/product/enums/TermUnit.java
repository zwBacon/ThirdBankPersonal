package com.target.ydbank.product.enums;

import java.util.Locale;

/**
 * 存期单位，对应 prd_product.term_unit。
 */
public enum TermUnit {

    /** 天 */
    DAY,

    /** 月 */
    MONTH,

    /** 年 */
    YEAR;

    /**
     * 规范化存期单位，非法值返回 null 由调用方判定。
     */
    public static TermUnit parse(String value) {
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
