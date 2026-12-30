package com.target.ydbank.config.platform.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 文件业务绑定请求：绑定后文件被业务引用，不可删除。
 */
@Data
public class FileBizDTO implements Serializable {

    private static final long serialVersionUID = 1L;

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

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
