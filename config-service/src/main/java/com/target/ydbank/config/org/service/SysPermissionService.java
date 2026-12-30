package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysPermissionQueryDTO;
import com.target.ydbank.config.org.dto.SysPermissionRoleVO;
import com.target.ydbank.config.org.dto.SysPermissionUpdateDTO;
import com.target.ydbank.config.org.dto.SysPermissionVO;

import java.util.List;

/**
 * 权限管理：查询、编辑名称与分组、启用与停用、查看引用角色。
 * <p>
 * 依据《菜单与权限》9.2、R-012、R-013：权限码由代码定义不可修改，权限资源只能由启动扫描注册；
 * 停用后网关拦截返回 423，故状态变更须递增权限版本号并发布通知。
 */
public interface SysPermissionService {

    /**
     * 分页查询权限资源。
     */
    Page<SysPermissionVO> page(SysPermissionQueryDTO query);

    /**
     * 编辑权限名称与分组，权限码与权限类型不可修改（R-012）。
     */
    void update(Long permissionId, SysPermissionUpdateDTO dto, String idempotentKey);

    /**
     * 启用权限资源。
     */
    void enable(Long permissionId, String idempotentKey);

    /**
     * 停用权限资源：网关拦截该权限码的调用并返回 423（R-013）。
     */
    void disable(Long permissionId, String idempotentKey);

    /**
     * 查看引用该权限资源的角色。
     */
    List<SysPermissionRoleVO> references(Long permissionId);
}
