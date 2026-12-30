package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 权限资源视图对象。
 */
@Data
public class SysPermissionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 权限资源 ID */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 所属页面菜单 ID，未归类为空 */
    private Long menuId;

    /** 所属页面菜单名称 */
    private String menuName;

    /** 权限码，由代码定义不可修改 */
    private String permCode;

    /** 权限名称 */
    private String permName;

    /** 权限类型：CREATE/DELETE/UPDATE/QUERY/TRADE/FILE/OTHER */
    private String permType;

    /** 权限分组，空值表示未分组待归类 */
    private String groupName;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
