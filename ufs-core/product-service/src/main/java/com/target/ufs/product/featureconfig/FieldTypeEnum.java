package com.target.ufs.product.featureconfig;

import lombok.Getter;

/**
 * 字段类型枚举（17 种，FEATURE_CONFIG_CONTRACT v1.0.2 §1）。
 *
 * <p>与前端 {@code FieldType} 联合类型一一对应；{@code code} 为 JSON 序列化值（小写）。</p>
 */
@Getter
public enum FieldTypeEnum {

    TEXT("text", "单行文本"),
    TEXTAREA("textarea", "多行文本"),
    AMOUNT("amount", "金额"),
    RATE("rate", "利率"),
    PERCENT("percent", "百分比"),
    INTEGER("integer", "整数"),
    DATE("date", "日期"),
    DATETIME("datetime", "日期时间"),
    SELECT("select", "单下拉"),
    MULTI_SELECT("multiSelect", "多选"),
    RADIO("radio", "单选"),
    SWITCH("switch", "开关"),
    READONLY("readonly", "只读"),
    ARRAY("array", "子表"),
    FILE("file", "文件"),
    IMAGE("image", "图片"),
    RICHTEXT("richtext", "富文本（降级 textarea）");

    private final String code;
    private final String desc;

    FieldTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static FieldTypeEnum of(String code) {
        if (code == null) return null;
        for (FieldTypeEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
