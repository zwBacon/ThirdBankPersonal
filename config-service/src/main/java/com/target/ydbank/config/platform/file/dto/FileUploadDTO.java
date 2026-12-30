package com.target.ydbank.config.platform.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 文件上传元信息：文件按模块、业务类型、业务 ID 归属（R-031）。
 */
@Data
public class FileUploadDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 文件编码，传相同编码即生成新版本且不覆盖历史版本（R-032） */
    @Size(max = 64, message = "文件编码长度不能超过 64")
    private String fileCode;

    /** 文件类型：UPLOADED / GENERATED / TEMPLATE */
    @Size(max = 32, message = "文件类型长度不能超过 32")
    private String fileType;

    /** 业务类型 */
    @NotBlank(message = "业务类型不能为空")
    @Size(max = 64, message = "业务类型长度不能超过 64")
    private String bizType;

    /** 业务对象 ID */
    @NotBlank(message = "业务对象 ID 不能为空")
    @Size(max = 64, message = "业务对象 ID 长度不能超过 64")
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
