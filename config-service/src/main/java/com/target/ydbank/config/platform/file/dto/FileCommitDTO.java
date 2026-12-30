package com.target.ydbank.config.platform.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 预签名上传完成后的元信息登记：不重复上传文件内容，只登记对象路径。
 */
@Data
public class FileCommitDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文件编码，相同编码生成新版本 */
    @Size(max = 64, message = "文件编码长度不能超过 64")
    private String fileCode;

    /** 文件名 */
    @NotBlank(message = "文件名不能为空")
    @Size(max = 256, message = "文件名长度不能超过 256")
    private String fileName;

    /** 存储桶 */
    @NotBlank(message = "存储桶不能为空")
    private String storageBucket;

    /** 对象路径 */
    @NotBlank(message = "对象路径不能为空")
    private String storagePath;

    /** 文件大小（字节） */
    @NotNull(message = "文件大小不能为空")
    private Long sizeBytes;

    /** MIME 类型 */
    @Size(max = 128, message = "MIME 类型长度不能超过 128")
    private String mimeType;

    /** 文件摘要 */
    @Size(max = 128, message = "文件摘要长度不能超过 128")
    private String fileHash;

    /** 文件类型 */
    @Size(max = 32, message = "文件类型长度不能超过 32")
    private String fileType;

    /** 业务类型 */
    @NotBlank(message = "业务类型不能为空")
    private String bizType;

    /** 业务对象 ID */
    @NotBlank(message = "业务对象 ID 不能为空")
    private String bizId;

    /** 业务对象编号 */
    @Size(max = 128, message = "业务对象编号长度不能超过 128")
    private String bizNo;

    /** 归类/分档 */
    @Size(max = 64, message = "归类长度不能超过 64")
    private String category;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
