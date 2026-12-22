package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 产品复制范围枚举（文档 3.1.7 copyScope）。
 * <p>ALL=全量复制，BASIC_ONLY=仅复制基础信息。</p>
 */
@Getter
public enum ProductCopyScopeEnum {

    ALL("ALL", "全量复制"),
    BASIC_ONLY("BASIC_ONLY", "仅复制基础信息");

    private final String code;
    private final String desc;

    ProductCopyScopeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ProductCopyScopeEnum of(String code) {
        if (code == null) return null;
        for (ProductCopyScopeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
