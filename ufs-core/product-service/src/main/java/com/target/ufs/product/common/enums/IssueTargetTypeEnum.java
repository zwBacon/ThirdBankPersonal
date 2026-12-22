package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 发行目标客群枚举（DDL target_type）。
 */
@Getter
public enum IssueTargetTypeEnum {

    INDIVIDUAL("INDIVIDUAL", "个人"),
    CORPORATE("CORPORATE", "企业"),
    ALL("ALL", "全部");

    private final String code;
    private final String desc;

    IssueTargetTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static IssueTargetTypeEnum of(String code) {
        if (code == null) return null;
        for (IssueTargetTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
