package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 附件上传登记请求：文件由前端经预签名地址直传对象存储，产品侧只登记元信息（R-031）。
 */
@Data
public class AttachmentUploadDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 附件编码 */
    @NotBlank(message = "附件编码不能为空")
    private String attachCode;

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
}
