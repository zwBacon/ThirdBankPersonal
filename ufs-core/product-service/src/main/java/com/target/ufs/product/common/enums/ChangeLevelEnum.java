package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 产品变更级别枚举（文档 5.1 changeLevel） */
@Getter
public enum ChangeLevelEnum {

    NORMAL("NORMAL", "普通"),
    IMPORTANT("IMPORTANT", "重要"),
    URGENT("URGENT", "紧急");

    private final String code;
    private final String desc;

    ChangeLevelEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ChangeLevelEnum of(String code) {
        if (code == null) return null;
        for (ChangeLevelEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}