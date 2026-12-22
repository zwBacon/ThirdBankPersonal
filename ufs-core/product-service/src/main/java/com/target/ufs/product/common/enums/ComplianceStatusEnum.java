package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 合规检查状态枚举（文档 5.1） */
@Getter
public enum ComplianceStatusEnum {

    PENDING("PENDING", "待检查"),
    PASS("PASS", "通过"),
    FAIL("FAIL", "未通过");

    private final String code;
    private final String desc;

    ComplianceStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ComplianceStatusEnum of(String code) {
        if (code == null) return null;
        for (ComplianceStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}