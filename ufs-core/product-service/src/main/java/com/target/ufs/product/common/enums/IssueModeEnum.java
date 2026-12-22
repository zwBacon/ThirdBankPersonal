package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 发行方式枚举（文档 5.1 issueMode）。
 */
@Getter
public enum IssueModeEnum {

    PUBLIC("PUBLIC", "公募"),
    PRIVATE("PRIVATE", "私募");

    private final String code;
    private final String desc;

    IssueModeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static IssueModeEnum of(String code) {
        if (code == null) return null;
        for (IssueModeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
