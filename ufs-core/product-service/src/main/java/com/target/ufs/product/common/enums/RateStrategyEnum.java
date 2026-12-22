package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 定价策略编码枚举（DDL strategy_code）。
 */
@Getter
public enum RateStrategyEnum {

    NEW_CUSTOMER("NEW_CUSTOMER", "新客加息"),
    VIP("VIP", "VIP 加息"),
    LARGE_AMOUNT("LARGE_AMOUNT", "大额加息"),
    APP_CHANNEL("APP_CHANNEL", "APP 渠道"),
    PROMOTION("PROMOTION", "活动促销");

    private final String code;
    private final String desc;

    RateStrategyEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static RateStrategyEnum of(String code) {
        if (code == null) return null;
        for (RateStrategyEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
