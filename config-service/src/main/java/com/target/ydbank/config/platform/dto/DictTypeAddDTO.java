package com.target.ydbank.config.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 字典类型新增请求：模块内唯一编码，归属模块取当前模块上下文（R-021）。
 */
@Data
public class DictTypeAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字典类型编码，模块内唯一 */
    @NotBlank(message = "字典类型编码不能为空")
    @Size(max = 64, message = "字典类型编码长度不能超过 64")
    private String dictTypeCode;

    /** 字典类型名称 */
    @NotBlank(message = "字典类型名称不能为空")
    @Size(max = 128, message = "字典类型名称长度不能超过 128")
    private String dictTypeName;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
