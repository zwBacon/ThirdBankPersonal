package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 产品变更类型枚举（文档 5.1 changeType） */
@Getter
public enum ChangeTypeEnum {

    RATE_CHANGE("RATE_CHANGE", "利率变更"),
    PARAM_CHANGE("PARAM_CHANGE", "参数变更"),
    STATUS_CHANGE("STATUS_CHANGE", "状态变更"),
    FEE_CHANGE("FEE_CHANGE", "费率变更");

    private final String code;
    private final String desc;

    ChangeTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ChangeTypeEnum of(String code) {
        if (code == null) return null;
        for (ChangeTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}