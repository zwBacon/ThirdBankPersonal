package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 上下架执行状态枚举（文档 5.1 shelfExecuteStatus） */
@Getter
public enum ShelfExecuteStatusEnum {

    PENDING("PENDING", "待执行"),
    EXECUTED("EXECUTED", "已执行"),
    FAILED("FAILED", "执行失败");

    private final String code;
    private final String desc;

    ShelfExecuteStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ShelfExecuteStatusEnum of(String code) {
        if (code == null) return null;
        for (ShelfExecuteStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}