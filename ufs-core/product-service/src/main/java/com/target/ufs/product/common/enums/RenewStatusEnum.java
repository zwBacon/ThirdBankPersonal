package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 续作状态枚举（文档 5.1 renewStatus） */
@Getter
public enum RenewStatusEnum {

    SUCCESS("SUCCESS", "成功"),
    FAILED("FAILED", "失败"),
    CANCELLED("CANCELLED", "已取消");

    private final String code;
    private final String desc;

    RenewStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static RenewStatusEnum of(String code) {
        if (code == null) return null;
        for (RenewStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}