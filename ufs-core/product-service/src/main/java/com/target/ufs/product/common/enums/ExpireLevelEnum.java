package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 到期预警等级枚举（文档 5.1 expireLevel）。
 * <p>B8 将以此替换 ProductExpireRecordServiceImpl.resolveLevel。</p>
 */
@Getter
public enum ExpireLevelEnum {

    URGENT("URGENT", "紧急"),
    IMPORTANT("IMPORTANT", "重要"),
    NORMAL("NORMAL", "普通");

    private final String code;
    private final String desc;

    ExpireLevelEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ExpireLevelEnum of(String code) {
        if (code == null) return null;
        for (ExpireLevelEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 根据剩余天数与阈值计算等级。
     * <p>当前代码里 {urgentDays=7, importantDays=30}；B6 时改为从 ProductBizProperties 取。</p>
     */
    public static ExpireLevelEnum of(int daysLeft, int urgentDays, int importantDays) {
        if (daysLeft <= urgentDays) return URGENT;
        if (daysLeft <= importantDays) return IMPORTANT;
        return NORMAL;
    }
}