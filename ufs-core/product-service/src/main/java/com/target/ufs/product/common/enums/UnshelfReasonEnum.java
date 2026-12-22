package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 下架原因枚举（DDL unshelf_reason）。
 */
@Getter
public enum UnshelfReasonEnum {

    SUSPEND("SUSPEND", "暂停"),
    RECALL("RECALL", "召回"),
    PERMANENT_OFF("PERMANENT_OFF", "永久下架"),
    AUTO_EXPIRE("AUTO_EXPIRE", "自动到期");

    private final String code;
    private final String desc;

    UnshelfReasonEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static UnshelfReasonEnum of(String code) {
        if (code == null) return null;
        for (UnshelfReasonEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
