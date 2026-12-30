package com.target.ydbank.config.platform.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 预签名上传参数：文件由调用方直传对象存储，避免服务间整包传输大文件。
 */
@Data
public class FilePresignUploadDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文件名 */
    @NotBlank(message = "文件名不能为空")
    @Size(max = 256, message = "文件名长度不能超过 256")
    private String fileName;

    /** 业务类型 */
    @NotBlank(message = "业务类型不能为空")
    @Size(max = 64, message = "业务类型长度不能超过 64")
    private String bizType;

    /** 业务对象 ID */
    @NotBlank(message = "业务对象 ID 不能为空")
    @Size(max = 64, message = "业务对象 ID 长度不能超过 64")
    private String bizId;
}
