package com.target.ydbank.config.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色模块范围授权，对应 sys_role_module：决定角色可管理的平台能力数据范围。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role_module")
public class SysRoleModule extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 角色 ID */
    private Long roleId;

    /** 可管理模块编码 */
    private String moduleCode;
}
