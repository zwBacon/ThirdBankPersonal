package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 利率模拟客户类型枚举（文档 3.7.3 customerType）。
 */
@Getter
public enum RateCustomerTypeEnum {

    NORMAL("NORMAL", "普通客户"),
    NEW("NEW", "新客"),
    VIP("VIP", "VIP 客户");

    private final String code;
    private final String desc;

    RateCustomerTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static RateCustomerTypeEnum of(String code) {
        if (code == null) return null;
        for (RateCustomerTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
