package com.target.ufs.product.common.enums;

import lombok.Getter;

/** 提醒发送状态枚举（文档 5.1 sendStatus） */
@Getter
public enum SendStatusEnum {

    SUCCESS("SUCCESS", "全部成功"),
    PARTIAL("PARTIAL", "部分成功"),
    FAILED("FAILED", "失败");

    private final String code;
    private final String desc;

    SendStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SendStatusEnum of(String code) {
        if (code == null) return null;
        for (SendStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}