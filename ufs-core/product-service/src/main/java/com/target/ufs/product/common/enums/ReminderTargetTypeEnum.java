package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 到期提醒目标类型枚举（文档 5.1 reminderTargetType）。
 */
@Getter
public enum ReminderTargetTypeEnum {

    CUSTOMER("CUSTOMER", "客户"),
    MANAGER("MANAGER", "客户经理"),
    OPERATOR("OPERATOR", "运营人员");

    private final String code;
    private final String desc;

    ReminderTargetTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ReminderTargetTypeEnum of(String code) {
        if (code == null) return null;
        for (ReminderTargetTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
