package com.target.ydbank.config.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 字典类型修改请求：仅可修改名称与备注描述。
 */
@Data
public class DictTypeUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字典类型名称 */
    @NotBlank(message = "字典类型名称不能为空")
    @Size(max = 128, message = "字典类型名称长度不能超过 128")
    private String dictTypeName;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
