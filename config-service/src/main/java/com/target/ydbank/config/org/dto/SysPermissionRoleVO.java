package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 权限资源引用角色，用于查看权限被哪些角色使用。
 */
@Data
public class SysPermissionRoleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 角色 ID */
    private Long roleId;

    /** 角色编码 */
    private String roleCode;

    /** 角色名称 */
    private String roleName;

    /** 角色状态：ENABLED / DISABLED */
    private String status;
}
