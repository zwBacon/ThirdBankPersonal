package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 业务布尔字符串枚举。
 * <p>v2.1 契约：响应包顶层 success 用原生 boolean，业务布尔用 "TRUE"/"FALSE" 字符串</p>
 */
@Getter
public enum BoolStrEnum {

    TRUE("TRUE", "是"),
    FALSE("FALSE", "否");

    private final String code;
    private final String desc;

    BoolStrEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /** 大小写不敏感，兼容 "true"/"TRUE" */
    public static BoolStrEnum of(String code) {
        if (code == null) return null;
        for (BoolStrEnum e : values()) {
            if (e.code.equalsIgnoreCase(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /** 解析为原生 boolean；非法值抛 IllegalArgumentException（严格模式） */
    public static boolean toBool(String code) {
        BoolStrEnum e = of(code);
        if (e == null) throw new IllegalArgumentException("非法布尔字符串: " + code);
        return e == TRUE;
    }

    /** 宽松解析：null/非法 → false */
    public static boolean toBoolSafe(String code) {
        return TRUE.code.equalsIgnoreCase(code);
    }

    /** 原生 boolean → 枚举字符串 */
    public static String fromBool(boolean b) {
        return b ? TRUE.code : FALSE.code;
    }
}