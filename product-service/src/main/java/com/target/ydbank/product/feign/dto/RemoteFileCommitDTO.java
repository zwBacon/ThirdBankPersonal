package com.target.ydbank.product.feign.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 文件元信息登记请求（服务间内部契约）：只登记对象路径，不重复传输文件内容（R-031）。
 */
@Data
public class RemoteFileCommitDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文件编码，相同编码生成新版本（R-032） */
    private String fileCode;

    /** 文件名 */
    private String fileName;

    /** 存储桶 */
    private String storageBucket;

    /** 对象路径 */
    private String storagePath;

    /** 文件大小（字节） */
    private Long sizeBytes;

    /** MIME 类型 */
    private String mimeType;

    /** 文件类型 */
    private String fileType;

    /** 业务类型 */
    private String bizType;

    /** 业务对象 ID */
    private String bizId;

    /** 业务对象编号 */
    private String bizNo;
}
