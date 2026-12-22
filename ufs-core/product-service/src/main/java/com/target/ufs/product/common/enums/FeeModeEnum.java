package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 费用计费模式枚举（文档 5.1 feeMode）。
 */
@Getter
public enum FeeModeEnum {

    FIXED("FIXED", "固定金额"),
    PERCENT("PERCENT", "按比例");

    private final String code;
    private final String desc;

    FeeModeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static FeeModeEnum of(String code) {
        if (code == null) return null;
        for (FeeModeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
