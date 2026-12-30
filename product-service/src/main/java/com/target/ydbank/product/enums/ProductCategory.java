package com.target.ydbank.product.enums;

import java.util.Locale;

/**
 * 产品大类，对应 prd_type.category。
 * <p>
 * 依据《产品中心》11.2：第一阶段启用活期存款、整存整取定期存款（DEPOSIT），
 * 理财类（FINANCE）保留字段定义与附件配置结构，暂不启用。
 */
public enum ProductCategory {

    /** 存款类 */
    DEPOSIT,

    /** 理财类，结构保留暂不启用 */
    FINANCE;

    /**
     * 规范化产品大类，非法值返回 null 由调用方判定。
     */
    public static ProductCategory parse(String value) {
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
