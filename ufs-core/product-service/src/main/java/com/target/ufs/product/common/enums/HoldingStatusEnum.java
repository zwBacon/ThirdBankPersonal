package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 客户持有状态枚举（文档 5.1 holdingStatus）。
 */
@Getter
public enum HoldingStatusEnum {

    HOLDING("HOLDING", "持有中"),
    MATURED("MATURED", "已到期"),
    REDEEMED("REDEEMED", "已赎回");

    private final String code;
    private final String desc;

    HoldingStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static HoldingStatusEnum of(String code) {
        if (code == null) return null;
        for (HoldingStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
