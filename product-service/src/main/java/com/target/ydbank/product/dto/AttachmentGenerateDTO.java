package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 单个附件生成请求。
 */
@Data
public class AttachmentGenerateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 附件编码 */
    @NotBlank(message = "附件编码不能为空")
    private String attachCode;
}
