package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 费用减免适用范围枚举。
 * <p>当前 {@code ProductFeeServiceImpl.simulate} 使用 VIP / NEW / ALL 三种范围。</p>
 */
@Getter
public enum FeeApplyScopeEnum {

    VIP("VIP", "VIP 客户"),
    NEW("NEW", "新客"),
    ALL("ALL", "全部客户");

    private final String code;
    private final String desc;

    FeeApplyScopeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static FeeApplyScopeEnum of(String code) {
        if (code == null) return null;
        for (FeeApplyScopeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
