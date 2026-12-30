package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.dto.SysRoleAddDTO;
import com.target.ydbank.config.org.dto.SysRoleDetailVO;
import com.target.ydbank.config.org.dto.SysRoleGrantDTO;
import com.target.ydbank.config.org.dto.SysRoleQueryDTO;
import com.target.ydbank.config.org.dto.SysRoleUpdateDTO;
import com.target.ydbank.config.org.dto.SysRoleVO;
import com.target.ydbank.config.org.dto.SysPermissionGroupVO;

import java.util.List;

/**
 * 角色管理：新增、修改、停用、删除、授权、查询。
 * <p>
 * 依据《配置中心 · 组织结构》8.4、《附录 C》R-010、R-039：超级管理员角色不可编辑、不可停用、不可删除；
 * 授权变更递增权限版本号并触发缓存失效。
 */
public interface SysRoleService {

    /**
     * 新增角色，角色编码全局唯一。
     *
     * @return 新角色 ID
     */
    Long add(SysRoleAddDTO dto, String idempotentKey);

    /**
     * 修改角色：角色编码不可修改，超级管理员角色不可编辑。
     */
    void update(Long roleId, SysRoleUpdateDTO dto, String idempotentKey);

    /**
     * 启用角色：状态流转使用条件更新，并重新发布角色授权缓存。
     */
    void enable(Long roleId, String idempotentKey);

    /**
     * 停用角色：状态流转使用条件更新，关联用户立即失去该角色权限。
     */
    void disable(Long roleId, String idempotentKey);

    /**
     * 删除角色：被岗位或用户引用时拒绝删除，超级管理员角色不可删除。
     */
    void delete(Long roleId, String idempotentKey);

    /**
     * 查询角色详情，含页面可见、接口权限与模块范围三部分授权。
     */
    SysRoleDetailVO getDetail(Long roleId);

    /**
     * 分页查询角色列表。
     */
    Page<SysRoleVO> page(SysRoleQueryDTO query);

    /**
     * 授权：页面可见、接口权限、模块范围整体替换，授权后递增权限版本号并发布失效通知。
     */
    void grant(Long roleId, SysRoleGrantDTO dto, String idempotentKey);

    /**
     * 查询权限码清单，按所属页面分组展示，供授权界面勾选。
     *
     * @param moduleCode 模块编码，为空表示全部模块
     */
    List<SysPermissionGroupVO> listPermissionOptions(String moduleCode);
}
