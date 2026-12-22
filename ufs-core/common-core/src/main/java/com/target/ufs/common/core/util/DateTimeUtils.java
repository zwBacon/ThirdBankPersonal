package com.target.ufs.common.core.util;

import com.target.ufs.common.core.constant.DateTimeConstants;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 时间工具（C14，严格按第 2 轮 Prompt 1.5 清单 4 个方法；无状态、无 Spring）。
 *
 * <p><b>方法清单</b>（禁止增删）：</p>
 * <ul>
 *   <li>{@link #nowStr()}：19 位 {@code yyyy-MM-dd HH:mm:ss}</li>
 *   <li>{@link #nowStrMs()}：23 位 {@code yyyy-MM-dd HH:mm:ss:SSS}（产品中心当前用）</li>
 *   <li>{@link #format(LocalDateTime, String)}：按 pattern 格式化</li>
 *   <li>{@link #parse(String, String)}：按 pattern 解析为 {@link LocalDateTime}</li>
 * </ul>
 *
 * <p><b>迁移说明</b>：产品中心 {@code DateTimeUtils} 的 {@code todayStr / format(LocalDate) /
 * parseDateTime / parseDate / toDayStart / toDayEnd} 均<b>不在</b>本类；</p>
 * <ul>
 *   <li>{@code toDayStart / toDayEnd}：属业务语义（区间查询），S3 迁到产品中心业务工具
 *       {@code com.target.ufs.product.common.util.ProductDateRangeUtils}</li>
 *   <li>其余调用点：S3 时按 {@code nowStr/nowStrMs/format/parse} + {@link DateTimeConstants} 组合替换</li>
 * </ul>
 *
 * @author ufs-core
 */
public final class DateTimeUtils {

    private DateTimeUtils() {
        throw new UnsupportedOperationException("工具类禁止实例化");
    }

    /**
     * 当前时间，19 位 {@code yyyy-MM-dd HH:mm:ss}。
     *
     * @return 当前时间字符串
     */
    public static String nowStr() {
        return LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern(DateTimeConstants.DATETIME));
    }

    /**
     * 当前时间，23 位 {@code yyyy-MM-dd HH:mm:ss:SSS}（毫秒冒号分隔）。
     *
     * @return 当前时间字符串
     */
    public static String nowStrMs() {
        return LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern(DateTimeConstants.DATETIME_MS));
    }

    /**
     * 按 pattern 格式化。
     *
     * @param time    时间；null 返回 null
     * @param pattern 格式（建议取 {@link DateTimeConstants} 常量）；null 返回 null
     * @return 格式化结果
     */
    public static String format(LocalDateTime time, String pattern) {
        if (time == null || pattern == null) {
            return null;
        }
        return time.format(DateTimeFormatter.ofPattern(pattern));
    }

    /**
     * 按 pattern 解析为 {@link LocalDateTime}。
     *
     * @param value   字符串；null 返回 null
     * @param pattern 格式（建议取 {@link DateTimeConstants} 常量）；null 返回 null
     * @return 解析结果
     * @throws java.time.format.DateTimeParseException 格式不匹配时
     */
    public static LocalDateTime parse(String value, String pattern) {
        if (value == null || pattern == null) {
            return null;
        }
        return LocalDateTime.parse(value, DateTimeFormatter.ofPattern(pattern));
    }
}
