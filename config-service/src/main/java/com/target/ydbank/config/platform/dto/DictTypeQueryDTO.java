package com.target.ydbank.config.platform.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 字典类型查询条件。
 */
@Data
public class DictTypeQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标模块编码，仅超级管理员可指定其他模块 */
    @Size(max = 32, message = "模块编码长度不能超过 32")
    private String moduleCode;

    /** 字典类型编码，模糊匹配 */
    @Size(max = 64, message = "字典类型编码长度不能超过 64")
    private String dictTypeCode;

    /** 字典类型名称，模糊匹配 */
    @Size(max = 128, message = "字典类型名称长度不能超过 128")
    private String dictTypeName;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    @Pattern(regexp = "ENABLED|DISABLED", message = "状态只能为 ENABLED 或 DISABLED")
    private String status;
}
