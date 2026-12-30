package com.target.ydbank.config.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 权限资源，对应 sys_permission：由服务启动扫描 {@code @Permission} 自动注册，
 * 权限码由代码定义不可修改（R-012），不可手工新增。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_permission")
public class SysPermission extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码 */
    private String moduleCode;

    /** 所属页面菜单 ID，未归类时为空 */
    private Long menuId;

    /** 权限码，全局唯一，由代码定义不可修改 */
    private String permCode;

    /** 权限名称 */
    private String permName;

    /** 权限类型：CREATE/DELETE/UPDATE/QUERY/TRADE/FILE/OTHER */
    private String permType;

    /** 权限分组，扫描新增为未分组（空值待归类） */
    private String groupName;

    /** 状态：ENABLED-启用 / DISABLED-停用（网关拦截返回 423） */
    private String status;

    /** 备注 */
    private String remark;
}
