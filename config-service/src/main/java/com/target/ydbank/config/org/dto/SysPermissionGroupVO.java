package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 按页面（菜单）分组的权限码清单，用于角色授权界面展示。
 */
@Data
public class SysPermissionGroupVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属页面菜单 ID，未归类为空 */
    private Long menuId;

    /** 所属页面菜单名称，未归类为“未分组” */
    private String menuName;

    /** 该页面下的权限码 */
    private List<SysPermissionOptionVO> permissions;
}
