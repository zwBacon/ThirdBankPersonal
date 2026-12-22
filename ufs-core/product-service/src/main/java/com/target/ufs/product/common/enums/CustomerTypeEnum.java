package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 客户类型枚举（文档 5.1 customerType）。
 */
@Getter
public enum CustomerTypeEnum {

    INDIVIDUAL("INDIVIDUAL", "个人"),
    CORPORATE("CORPORATE", "企业");

    private final String code;
    private final String desc;

    CustomerTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static CustomerTypeEnum of(String code) {
        if (code == null) return null;
        for (CustomerTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
