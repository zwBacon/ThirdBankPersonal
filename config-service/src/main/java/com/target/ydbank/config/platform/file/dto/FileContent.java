package com.target.ydbank.config.platform.file.dto;

import java.io.InputStream;

/**
 * 文件下载结果：以流的方式回传，避免整包读入内存（R-031 大文件场景）。
 *
 * @param fileName    文件名
 * @param mimeType    MIME 类型
 * @param sizeBytes   文件大小
 * @param inputStream 对象存储数据流，调用方负责关闭
 */
public record FileContent(String fileName, String mimeType, Long sizeBytes, InputStream inputStream) {
}
