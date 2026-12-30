package com.target.ydbank.config.platform.file.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文件版本视图对象。
 */
@Data
public class FileVersionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 版本记录 ID */
    private Long id;

    /** 版本号 */
    private Integer versionNo;

    /** 该版本文件名 */
    private String fileName;

    /** 存储桶 */
    private String storageBucket;

    /** 对象路径，历史版本独立对象 */
    private String storagePath;

    /** 文件大小（字节） */
    private Long sizeBytes;

    /** 文件摘要 */
    private String fileHash;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;
}
