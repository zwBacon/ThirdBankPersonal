package com.target.ufs.customer.common.enums;

import lombok.Getter;

/**
 * 客户-账户关系状态枚举
 */
@Getter
public enum RelStatusEnum {
    INVALID(0, "无效"),
    VALID(1, "有效");

    private final int code;
    private final String desc;

    RelStatusEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
