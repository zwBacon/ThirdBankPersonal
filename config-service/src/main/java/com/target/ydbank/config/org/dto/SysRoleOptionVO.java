package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 角色下拉选项，用于岗位列表回显岗位角色。
 */
@Data
public class SysRoleOptionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 角色 ID */
    private Long id;

    /** 角色编码 */
    private String roleCode;

    /** 角色名称 */
    private String roleName;
}
