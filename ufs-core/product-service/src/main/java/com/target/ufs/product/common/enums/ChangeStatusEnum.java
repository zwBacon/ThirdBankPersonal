package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 产品变更状态枚举（文档 5.1 changeStatus） */
@Getter
public enum ChangeStatusEnum {

    DRAFT("DRAFT", "草稿"),
    PENDING("PENDING", "待审批"),
    APPROVED("APPROVED", "已通过"),
    REJECTED("REJECTED", "已驳回");

    private final String code;
    private final String desc;

    ChangeStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ChangeStatusEnum of(String code) {
        if (code == null) return null;
        for (ChangeStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}