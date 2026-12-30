package com.target.ydbank.config.platform.file.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件，对应 plt_file：统一存储于对象存储，按模块、业务类型、业务 ID 归属（R-031）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_file")
public class PltFile extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 文件编码，模块内用于识别同名文件与版本归并 */
    private String fileCode;

    /** 文件名 */
    private String fileName;

    /** 文件类型：UPLOADED-上传 / GENERATED-生成 / TEMPLATE-模板 */
    private String fileType;

    /** 文件后缀 */
    private String fileSuffix;

    /** MIME 类型 */
    private String mimeType;

    /** 文件大小（字节） */
    private Long sizeBytes;

    /** 对象存储桶 */
    private String storageBucket;

    /** 对象存储路径 */
    private String storagePath;

    /** 归类/分档 */
    private String category;

    /** 当前版本号，从 1 递增 */
    private Integer currentVersion;

    /** 状态：ENABLED-有效 / DISABLED-失效 */
    private String status;

    /** 备注 */
    private String remark;
}
