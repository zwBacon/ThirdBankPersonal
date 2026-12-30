package com.target.ydbank.config.platform.file.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文件视图对象。
 */
@Data
public class FileVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文件 ID */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 文件编码 */
    private String fileCode;

    /** 文件名 */
    private String fileName;

    /** 文件类型 */
    private String fileType;

    /** 文件后缀 */
    private String fileSuffix;

    /** MIME 类型 */
    private String mimeType;

    /** 文件大小（字节） */
    private Long sizeBytes;

    /** 存储桶 */
    private String storageBucket;

    /** 对象路径 */
    private String storagePath;

    /** 归类/分档 */
    private String category;

    /** 当前版本号 */
    private Integer currentVersion;

    /** 状态：ENABLED-有效 / DISABLED-失效 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;
}
