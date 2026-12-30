package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 权限资源修改请求：仅可编辑名称与分组；权限码由代码定义不可修改（R-012）。
 */
@Data
public class SysPermissionUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 权限名称 */
    @NotBlank(message = "权限名称不能为空")
    @Size(max = 128, message = "权限名称长度不能超过 128")
    private String permName;

    /** 权限分组，用于归并未分组权限 */
    @Size(max = 128, message = "权限分组长度不能超过 128")
    private String groupName;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
