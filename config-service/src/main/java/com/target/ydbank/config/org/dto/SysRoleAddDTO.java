package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 角色新增请求。
 * <p>
 * 角色编码全局唯一且创建后不可修改；新增角色为业务角色，超级管理员角色由初始化数据内置。
 */
@Data
public class SysRoleAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 角色编码，全局唯一 */
    @NotBlank(message = "角色编码不能为空")
    @Size(max = 64, message = "角色编码长度不能超过 64")
    private String roleCode;

    /** 角色名称 */
    @NotBlank(message = "角色名称不能为空")
    @Size(max = 128, message = "角色名称长度不能超过 128")
    private String roleName;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
