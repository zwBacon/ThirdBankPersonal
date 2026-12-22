package com.target.ufs.product.common.util;

import com.target.ufs.common.core.constant.DateTimeConstants;
import com.target.ufs.common.core.util.DateTimeUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 产品中心日期区间 / 兼容工具（S3 从原 {@code DateTimeUtils} 拆出业务方法）。
 *
 * <p>与 core {@code DateTimeUtils} 的分工：core 只保留 {@code nowStr / nowStrMs / format / parse}
 * 四个通用方法；本类承接产品中心专属的区间转换与紧凑日期适配。</p>
 *
 * <p><b>为什么 23 位</b>：产品中心 DB 当前存 23 位（D3 裁决，P2 待办再统一 19 位）。</p>
 *
 * <p><b>内部调用约定</b>：本类<b>唯一</b>依赖 core 的 {@link DateTimeUtils}；
 * 业务代码应调用本类（{@link #nowStr()} 等），不要直接引 core {@code DateTimeUtils.nowStrMs()}，
 * 便于 P2 统一改造时只改本类一处。</p>
 *
 * @author ufs-core
 */
public final class ProductDateRangeUtils {

    private ProductDateRangeUtils() {
        throw new UnsupportedOperationException("工具类禁止实例化");
    }

    /** 时间格式化器（23 位毫秒冒号）。 */
    public static final DateTimeFormatter DATETIME =
            DateTimeFormatter.ofPattern(DateTimeConstants.DATETIME_MS);

    /** 日期格式化器（紧凑 yyyyMMdd）。 */
    public static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern(DateTimeConstants.DATE_COMPACT);

    /**
     * 当前时间（23 位），D3 强制产品中心统一使用本方法保持 DB 23 位。
     *
     * @return 23 位当前时间字符串
     */
    public static String nowStr() {
        return DateTimeUtils.nowStrMs();
    }

    /**
     * 今天，{@code yyyyMMdd} 紧凑格式。
     *
     * @return 今天字符串
     */
    public static String todayStr() {
        return LocalDate.now().format(DATE);
    }

    /**
     * 格式化 {@link LocalDateTime}（23 位）。
     *
     * @param time 时间；null 返回 null
     * @return 23 位时间字符串
     */
    public static String format(LocalDateTime time) {
        return time == null ? null : time.format(DATETIME);
    }

    /**
     * 格式化 {@link LocalDate}（紧凑 yyyyMMdd）。
     *
     * @param date 日期；null 返回 null
     * @return 紧凑日期字符串
     */
    public static String format(LocalDate date) {
        return date == null ? null : date.format(DATE);
    }

    /**
     * 解析 23 位时间串。
     *
     * @param value 时间串；null 返回 null
     * @return {@link LocalDateTime}
     */
    public static LocalDateTime parseDateTime(String value) {
        return value == null ? null : LocalDateTime.parse(value, DATETIME);
    }

    /**
     * 解析紧凑日期串（{@code yyyyMMdd}）。
     *
     * @param value 日期串；null 返回 null
     * @return {@link LocalDate}
     */
    public static LocalDate parseDate(String value) {
        return value == null ? null : LocalDate.parse(value, DATE);
    }

    /**
     * {@code yyyyMMdd} 转当天起始时间（23 位）。
     *
     * @param yyyyMMdd 日期串；null/blank 返回 null；长度非 8 返回原值
     * @return {@code "2026-10-01 00:00:00:000"}
     */
    public static String toDayStart(String yyyyMMdd) {
        if (yyyyMMdd == null || yyyyMMdd.isBlank()) return null;
        String s = yyyyMMdd.trim().replace("-", "");
        if (s.length() != 8) return yyyyMMdd;
        return s.substring(0, 4) + "-" + s.substring(4, 6) + "-" + s.substring(6, 8) + " 00:00:00:000";
    }

    /**
     * {@code yyyyMMdd} 转当天结束时间（23 位）。
     *
     * @param yyyyMMdd 同 {@link #toDayStart(String)}
     * @return {@code "2026-10-01 23:59:59:999"}
     */
    public static String toDayEnd(String yyyyMMdd) {
        if (yyyyMMdd == null || yyyyMMdd.isBlank()) return null;
        String s = yyyyMMdd.trim().replace("-", "");
        if (s.length() != 8) return yyyyMMdd;
        return s.substring(0, 4) + "-" + s.substring(4, 6) + "-" + s.substring(6, 8) + " 23:59:59:999";
    }
}
