package com.target.ydbank.config.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色权限授权，对应 sys_role_permission：以权限码为原子单位，跨页面同码去重（R-010）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role_permission")
public class SysRolePermission extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 角色 ID */
    private Long roleId;

    /** 权限资源 ID */
    private Long permissionId;
}
