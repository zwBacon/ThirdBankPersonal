package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 产品变更生效状态枚举（DDL apply_status）。
 * <p>用于 {@code AurumProductChange.applyStatus}。</p>
 */
@Getter
public enum ChangeApplyStatusEnum {

    NOT_APPLIED("NOT_APPLIED", "未生效"),
    APPLIED("APPLIED", "已生效");

    private final String code;
    private final String desc;

    ChangeApplyStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ChangeApplyStatusEnum of(String code) {
        if (code == null) return null;
        for (ChangeApplyStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
