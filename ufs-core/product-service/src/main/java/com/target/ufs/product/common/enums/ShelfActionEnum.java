package com.target.ufs.product.common.enums;

import lombok.Getter;

/**
 * 上下架动作枚举（文档 5.1 shelfActionType）。
 */
@Getter
public enum ShelfActionEnum {

    ON_SHELF("ON_SHELF", "上架", "ON_SALE"),
    OFF_SHELF("OFF_SHELF", "下架", "OFF_SHELF"),
    /** 回滚：目标状态由调用方根据回滚前状态决定，此处为 null */
    ROLLBACK("ROLLBACK", "回滚", null);

    private final String code;
    private final String desc;
    /** 该动作执行后产品目标状态；ROLLBACK 为 null */
    private final String targetStatus;

    ShelfActionEnum(String code, String desc, String targetStatus) {
        this.code = code;
        this.desc = desc;
        this.targetStatus = targetStatus;
    }

    public static ShelfActionEnum of(String code) {
        if (code == null) return null;
        for (ShelfActionEnum e : values()) {
            if (e.code.equals(code)) return e;
        }
        return null;
    }

    public static boolean isValid(String code) {
        return of(code) != null;
    }

    /**
     * 计算该动作执行后的产品目标状态。
     * <p>B8 将以此替换 ProductShelfServiceImpl.resolveNewProductStatus。</p>
     * <p>注意：{@code unshelfReason == "SUSPEND"} 时下架应转为 SUSPENDED，
     * 但 SUSPEND 的语义属 unshelfReason（不属于 shelfAction），本枚举不硬编码判断；
     * 建议 B8 或 B4 阶段引入 UnshelfReasonEnum 后再完整收口。</p>
     */
    public String getTargetStatus() {
        return targetStatus;
    }
}