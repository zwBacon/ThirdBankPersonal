package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色详情：角色基本信息与三部分授权。
 * <p>
 * 页面可见为菜单 ID 集合（模块 → 菜单 → 页面），接口权限为权限码集合（原子单位，跨页面去重），
 * 模块范围为可管理 module_code 集合。
 */
@Data
public class SysRoleDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 角色 ID */
    private Long id;

    /** 角色编码 */
    private String roleCode;

    /** 角色名称 */
    private String roleName;

    /** 角色类型：SYSTEM-内置角色 / BUSINESS-业务角色 */
    private String roleType;

    /** 是否超级管理员角色：1-是 / 0-否 */
    private Integer superAdminFlag;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 页面可见：已授权菜单 ID */
    private List<Long> menuIds;

    /** 接口权限：已授权权限码 */
    private List<String> permissionCodes;

    /** 模块范围：可管理模块编码 */
    private List<String> moduleCodes;
}
