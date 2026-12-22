package com.target.ufs.customer.common.enums;

import lombok.Getter;

/**
 * 客户状态枚举
 */
@Getter
public enum CustStatusEnum {
    FROZEN(0, "冻结"),
    NORMAL(1, "正常");

    private final int code;
    private final String desc;

    CustStatusEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
