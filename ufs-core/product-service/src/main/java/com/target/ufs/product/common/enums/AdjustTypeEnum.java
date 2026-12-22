package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 定价调整类型枚举（文档 5.1 adjustType）。
 */
@Getter
public enum AdjustTypeEnum {

    ADD("ADD", "加息"),
    SUB("SUB", "减息");

    private final String code;
    private final String desc;

    AdjustTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static AdjustTypeEnum of(String code) {
        if (code == null) return null;
        for (AdjustTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
