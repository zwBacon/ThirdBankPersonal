package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 权限资源选项，用于角色授权时勾选接口权限。
 */
@Data
public class SysPermissionOptionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 权限码，授权原子单位 */
    private String permCode;

    /** 权限名称 */
    private String permName;

    /** 权限类型：CREATE/DELETE/UPDATE/QUERY/TRADE/FILE/OTHER */
    private String permType;

    /** 所属页面菜单 ID，未归类为空 */
    private Long menuId;

    /** 所属页面菜单名称 */
    private String menuName;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;
}
