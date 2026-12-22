package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 发行批次状态枚举（文档 5.1） */
@Getter
public enum IssueStatusEnum {

    PENDING("PENDING", "待发行"),
    ISSUING("ISSUING", "发行中"),
    COMPLETED("COMPLETED", "已完成"),
    CANCELLED("CANCELLED", "已取消");

    private final String code;
    private final String desc;

    IssueStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static IssueStatusEnum of(String code) {
        if (code == null) return null;
        for (IssueStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}