package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 产品参数作用域枚举（DDL param_scope）。
 */
@Getter
public enum ParamScopeEnum {

    INHERITED("INHERITED", "继承（只读）"),
    CUSTOM("CUSTOM", "特有（可编辑）");

    private final String code;
    private final String desc;

    ParamScopeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ParamScopeEnum of(String code) {
        if (code == null) return null;
        for (ParamScopeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
