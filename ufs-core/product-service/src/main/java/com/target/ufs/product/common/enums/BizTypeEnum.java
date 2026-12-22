package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 统一提交审批的业务类型枚举（文档 3.26.5）。
 * <p>注意：仅覆盖 3.26.5 统一入口的 6 种业务，审计日志 bizType 更广，不用此枚举</p>
 */
@Getter
public enum BizTypeEnum {

    PRODUCT("PRODUCT", "产品"),
    PRODUCT_ISSUE("PRODUCT_ISSUE", "发行准入"),
    CHANGE("CHANGE", "产品变更"),
    RATE("RATE", "利率"),
    FEE("FEE", "费率"),
    QUOTA("QUOTA", "额度"),
    SHELF("SHELF", "上下架");

    private final String code;
    private final String desc;

    BizTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static BizTypeEnum of(String code) {
        if (code == null) return null;
        for (BizTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}