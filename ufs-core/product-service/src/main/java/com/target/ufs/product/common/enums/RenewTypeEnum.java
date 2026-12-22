package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 续作类型枚举（文档 5.1 renewType） */
@Getter
public enum RenewTypeEnum {

    MANUAL("MANUAL", "手动"),
    AUTO("AUTO", "自动");

    private final String code;
    private final String desc;

    RenewTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static RenewTypeEnum of(String code) {
        if (code == null) return null;
        for (RenewTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}