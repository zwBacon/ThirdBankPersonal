package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 生命周期阶段（三维之一）。
 * 铁律 4：中文只来自字典 LIFECYCLE_STAGE，本枚举仅提供 code 与校验。
 */
@Getter
public enum LifecycleStageEnum {

    RESEARCH_PENDING("RESEARCH_PENDING"),
    ISSUE_PREPARING("ISSUE_PREPARING"),
    ON_SALE("ON_SALE"),
    IN_FORCE("IN_FORCE"),
    TERMINATED("TERMINATED"),

    /* ==================== v2.2 新字典码（LIFECYCLE_STAGE） ==================== */
    RESEARCH_ADMISSION("RESEARCH_ADMISSION"),
    ISSUANCE_PREP("ISSUANCE_PREP"),
    ISSUED("ISSUED");

    private final String code;

    LifecycleStageEnum(String code) { this.code = code; }

    public static LifecycleStageEnum of(String code) {
        for (LifecycleStageEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) { return of(code) != null; }
}
