package com.target.ydbank.product.enums;

import java.util.Locale;

/**
 * 字段所属阶段，对应 prd_field_def.stage。
 * <p>
 * 依据《产品中心》11.4、11.5：DECLARE 驱动产品申报表单，ISSUE 驱动发行信息补充表单。
 */
public enum FieldStage {

    /** 申报阶段 */
    DECLARE,

    /** 发行阶段 */
    ISSUE;

    /**
     * 规范化阶段，非法值返回 null 由调用方判定。
     */
    public static FieldStage parse(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
