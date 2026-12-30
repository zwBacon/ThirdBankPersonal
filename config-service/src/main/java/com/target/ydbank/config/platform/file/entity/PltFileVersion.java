package com.target.ydbank.config.platform.file.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件版本，对应 plt_file_version：同名文件生成新版本，不覆盖历史版本（R-032）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_file_version")
public class PltFileVersion extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 所属文件 ID */
    private Long fileId;

    /** 版本号，从 1 递增 */
    private Integer versionNo;

    /** 该版本文件名 */
    private String fileName;

    /** 对象存储桶 */
    private String storageBucket;

    /** 对象存储路径，每个版本独立对象，历史版本保留 */
    private String storagePath;

    /** 文件大小（字节） */
    private Long sizeBytes;

    /** 文件摘要，用于校验 */
    private String fileHash;

    /** 备注 */
    private String remark;
}
