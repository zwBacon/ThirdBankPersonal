package com.target.ufs.common.core.constant;

/**
 * 时间格式常量（C10，从产品中心 {@code DateTimeUtils} 拆出常量部分）。
 *
 * <p><b>23 位 {@link #DATETIME_MS}</b>：产品中心当前 DB 存 23 位（毫秒冒号分隔）；
 * core 保留该常量供产品中心过渡使用（P2 待办再统一为 19 位，见 D3 / PRODUCT_BACKEND 16 章）。</p>
 *
 * @author ufs-core
 */
public final class DateTimeConstants {

    private DateTimeConstants() {
        throw new UnsupportedOperationException("常量类禁止实例化");
    }

    /** 时间格式：{@code yyyy-MM-dd HH:mm:ss}（19 位）。 */
    public static final String DATETIME = "yyyy-MM-dd HH:mm:ss";

    /** 日期格式：{@code yyyy-MM-dd}。 */
    public static final String DATE = "yyyy-MM-dd";

    /**
     * 时间格式：{@code yyyy-MM-dd HH:mm:ss:SSS}（23 位，毫秒冒号分隔）。
     * <p>产品中心当前 DB 存此格式；P2 待办改 19 位后再废弃本常量。</p>
     */
    public static final String DATETIME_MS = "yyyy-MM-dd HH:mm:ss:SSS";

    /** 日期紧凑格式：{@code yyyyMMdd}。 */
    public static final String DATE_COMPACT = "yyyyMMdd";
}
