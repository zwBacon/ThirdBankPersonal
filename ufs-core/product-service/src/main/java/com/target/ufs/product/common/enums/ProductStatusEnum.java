package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 产品状态枚举（文档 5.1 严格 9 态）。
 */
@Getter
public enum ProductStatusEnum {

    DRAFT("DRAFT", "草稿"),
    PENDING_REVIEW("PENDING_REVIEW", "待审核"),
    REVIEWED("REVIEWED", "已审核"),
    PENDING_ISSUE("PENDING_ISSUE", "待发行"),
    ISSUING("ISSUING", "发行中"),
    ON_SALE("ON_SALE", "在售"),
    SUSPENDED("SUSPENDED", "暂停"),
    OFF_SHELF("OFF_SHELF", "下架"),
    ARCHIVED("ARCHIVED", "归档");

    private final String code;
    private final String desc;

    ProductStatusEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ProductStatusEnum of(String code) {
        if (code == null) return null;
        for (ProductStatusEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 是否可编辑（文档 3.1.5：仅草稿/已下架状态可修改）。
     * <p>B8 将以此替换 AurumProductServiceImpl.updateProduct 中的 Set.of(...)</p>
     */
    public static boolean isEditable(String code) {
        ProductStatusEnum e = of(code);
        return e == DRAFT || e == OFF_SHELF;
    }
}