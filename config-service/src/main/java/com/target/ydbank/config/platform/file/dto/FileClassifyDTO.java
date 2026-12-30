package com.target.ydbank.config.platform.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 文件归类/分档与业务绑定请求。
 */
@Data
public class FileClassifyDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 归类/分档 */
    @NotBlank(message = "归类不能为空")
    @Size(max = 64, message = "归类长度不能超过 64")
    private String category;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
