package com.target.ydbank.config.org.service;

import com.target.ydbank.iam.core.contract.dto.ConfigMenuNodeDTO;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.core.contract.dto.PasswordResetCommand;
import com.target.ydbank.iam.core.contract.dto.PasswordUpdateCommand;

import java.util.List;

/**
 * 配置中心用户契约实现（供 iam-service 内部调用）。
 * <p>
 * 依据《安全与认证》7.1~7.4、7.6、《组织结构》8.5：提供登录要素、密码维护、菜单树、权限码与模块范围。
 * 超级管理员的菜单、权限码与模块范围由用户 {@code superAdmin} 标志直接给出全量。
 */
public interface SysUserContractService {

    /**
     * 按用户名查询登录所需用户信息，含 BCrypt 密码哈希，仅限服务间内部调用。
     */
    ConfigUserDTO getUserByUsername(String username);

    /**
     * 清除首登标志，用户完成首登改密后调用。
     */
    void clearFirstLoginFlag(Long userId);

    /**
     * 重置密码为初始口令并置首登标志（R-007）。
     */
    void resetPassword(Long userId, PasswordResetCommand command);

    /**
     * 更新密码哈希，仅接收 BCrypt 哈希。
     */
    void updatePassword(Long userId, PasswordUpdateCommand command);

    /**
     * 查询用户可见菜单树，按「模块 → 菜单 → 页面」组装。
     * 超级管理员返回全部启用且可见菜单，不读取角色菜单关联。
     */
    List<ConfigMenuNodeDTO> getUserMenuTree(Long userId);

    /**
     * 查询用户权限码集合。普通用户为岗位角色权限 ∪ 附加角色权限（R-009）；
     * 超级管理员返回全部启用权限码，不读取角色权限关联。
     */
    List<String> getUserPermissions(Long userId);

    /**
     * 查询用户可管理模块范围。超级管理员返回全部启用模块。
     */
    List<String> getUserModuleScopes(Long userId);
}
