package com.target.ydbank.config.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色，对应 sys_role：连接用户、权限、岗位与模块范围的授权中枢。
 * <p>
 * 依据《配置中心 · 组织结构》8.4、《附录 C》R-009、R-010、R-039。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class SysRole extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 角色编码，全局唯一，创建后不可修改 */
    private String roleCode;

    /** 角色名称 */
    private String roleName;

    /** 角色类型：SYSTEM-内置角色 / BUSINESS-业务角色 */
    private String roleType;

    /** 是否超级管理员角色：1-是（不可编辑、停用、删除）/ 0-否 */
    private Integer superAdminFlag;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
