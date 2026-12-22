package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 产品大类枚举（DDL product_category）。
 * <p>当前 DDL 明确默认值为 DEPOSIT，其余大类待业务确认后补充。</p>
 */
@Getter
public enum ProductCategoryEnum {

    DEPOSIT("DEPOSIT", "存款");

    private final String code;
    private final String desc;

    ProductCategoryEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ProductCategoryEnum of(String code) {
        if (code == null) return null;
        for (ProductCategoryEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
