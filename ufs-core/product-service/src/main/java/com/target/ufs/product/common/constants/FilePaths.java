package com.target.ufs.product.common.constants;

/**
 * 文件路径常量（B7）。
 * <p>当前仅用于产品导出，未来其他导出/附件场景可复用 {@link #EXPORT_PREFIX}。</p>
 */
public final class FilePaths {

    private FilePaths() {}

    /** 导出文件目录前缀 */
    public static final String EXPORT_PREFIX = "/files/export/";

    /**
     * 产品导出文件 URL：{@code /files/export/product_{date}.{format}}
     *
     * @param date   日期（yyyyMMdd）
     * @param format 文件格式（xlsx / pdf）
     */
    public static String productExport(String date, String format) {
        return EXPORT_PREFIX + "product_" + date + "." + format;
    }
}