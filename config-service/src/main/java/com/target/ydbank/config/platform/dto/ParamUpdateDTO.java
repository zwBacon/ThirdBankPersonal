package com.target.ydbank.config.platform.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 参数值修改请求：参数键不可改，仅允许修改值（变更留审计）。
 */
@Data
public class ParamUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 参数值 */
    @Size(max = 2000, message = "参数值长度不能超过 2000")
    private String paramValue;

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
