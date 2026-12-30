package com.target.ydbank.iam.support;

/**
 * 字符串长度裁剪工具，保证写库字段不超过表结构定义长度。
 */
public final class Texts {

    private Texts() {
    }

    public static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
