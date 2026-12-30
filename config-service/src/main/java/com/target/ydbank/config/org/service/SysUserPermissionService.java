package com.target.ydbank.config.org.service;

import java.util.Set;

/**
 * 用户权限并集计算。
 * <p>
 * 依据 R-009：用户权限 = 岗位角色权限 ∪ 附加角色权限；停用角色不贡献任何权限。
 */
public interface SysUserPermissionService {

    /**
     * 计算用户最终权限码集合，跨角色同码去重（R-010）。
     *
     * @param userId 用户 ID
     * @return 权限码集合，无权限时为空集合
     */
    Set<String> resolveUserPermissions(Long userId);

    /**
     * 计算用户生效中的角色 ID 集合：岗位角色与附加角色取并集，且仅保留启用中的角色。
     * <p>
     * 登录所需的角色编码、菜单树与模块范围均以此为基础。
     *
     * @param userId 用户 ID
     * @return 生效角色 ID，岗位角色在前
     */
    Set<Long> resolveActiveRoleIds(Long userId);
}
