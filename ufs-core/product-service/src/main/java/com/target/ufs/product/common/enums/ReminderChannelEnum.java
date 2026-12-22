package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 到期提醒渠道枚举（文档 5.1 reminderChannel）。
 */
@Getter
public enum ReminderChannelEnum {

    SMS("SMS", "短信"),
    APP_PUSH("APP_PUSH", "APP 推送"),
    PHONE("PHONE", "电话"),
    EMAIL("EMAIL", "邮件"),
    WECHAT("WECHAT", "微信");

    private final String code;
    private final String desc;

    ReminderChannelEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ReminderChannelEnum of(String code) {
        if (code == null) return null;
        for (ReminderChannelEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
