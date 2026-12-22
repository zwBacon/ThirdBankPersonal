package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 自动转存利率类型枚举（文档 5.1 renewRateType）。
 */
@Getter
public enum RenewRateTypeEnum {

    SAME("SAME", "原利率"),
    CURRENT("CURRENT", "到期日利率"),
    CUSTOM("CUSTOM", "自定义");

    private final String code;
    private final String desc;

    RenewRateTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static RenewRateTypeEnum of(String code) {
        if (code == null) return null;
        for (RenewRateTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
