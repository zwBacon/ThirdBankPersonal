package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 费用模拟场景枚举（文档 3.8.4 scene）。
 */
@Getter
public enum FeeSceneEnum {

    OPEN("OPEN", "开户"),
    WITHDRAW("WITHDRAW", "支取"),
    TRANSFER("TRANSFER", "转让");

    private final String code;
    private final String desc;

    FeeSceneEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static FeeSceneEnum of(String code) {
        if (code == null) return null;
        for (FeeSceneEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
