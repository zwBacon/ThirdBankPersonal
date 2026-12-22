package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 到期提醒频率枚举（文档 5.1 reminderFreqType）。
 */
@Getter
public enum ReminderFreqTypeEnum {

    ONCE("ONCE", "一次性"),
    DAILY("DAILY", "每日"),
    WEEKLY("WEEKLY", "每周");

    private final String code;
    private final String desc;

    ReminderFreqTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ReminderFreqTypeEnum of(String code) {
        if (code == null) return null;
        for (ReminderFreqTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
