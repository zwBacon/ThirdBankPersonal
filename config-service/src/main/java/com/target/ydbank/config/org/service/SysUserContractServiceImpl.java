package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ydbank.config.org.dto.SysMenuRowVO;
import com.target.ydbank.config.org.entity.SysRole;
import com.target.ydbank.config.org.entity.SysUser;
import com.target.ydbank.config.org.mapper.SysMenuMapper;
import com.target.ydbank.config.org.mapper.SysPermissionMapper;
import com.target.ydbank.config.org.mapper.SysRoleMapper;
import com.target.ydbank.config.org.mapper.SysUserMapper;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.ConfigMenuNodeDTO;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.core.contract.dto.PasswordResetCommand;
import com.target.ydbank.iam.core.contract.dto.PasswordUpdateCommand;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 配置中心用户契约实现：登录要素、密码维护、菜单树、权限码与模块范围。
 * <p>
 * 依据《安全与认证》7.1~7.4、7.6：登录需要密码哈希、首登标志、角色与模块范围；
 * 普通用户权限并集遵循 R-009；超级管理员的菜单、权限码与模块范围由 {@code superAdmin} 标志直接给出全量，
 * 不读取角色菜单、角色权限、角色模块关联表。密码只接收/返回哈希。
 */
@Service
public class SysUserContractServiceImpl implements SysUserContractService {

    /** 首登标志：须先改密 */
    private static final int FIRST_LOGIN_FLAG = 1;

    /** 超级管理员用户标识 */
    private static final int SUPER_ADMIN_FLAG = 1;

    private final SysUserMapper sysUserMapper;

    private final SysRoleMapper sysRoleMapper;

    private final SysMenuMapper sysMenuMapper;

    private final SysPermissionMapper sysPermissionMapper;

    private final SysUserPermissionService sysUserPermissionService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final String initialPassword;

    public SysUserContractServiceImpl(SysUserMapper sysUserMapper, SysRoleMapper sysRoleMapper,
                                      SysMenuMapper sysMenuMapper, SysPermissionMapper sysPermissionMapper,
                                      SysUserPermissionService sysUserPermissionService,
                                      @Value("${ydbank.config.initial-password:Ydbank@123456}") String initialPassword) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.sysPermissionMapper = sysPermissionMapper;
        this.sysUserPermissionService = sysUserPermissionService;
        this.initialPassword = initialPassword;
    }

    @Override
    public ConfigUserDTO getUserByUsername(String username) {
        SysUser user = StringUtils.hasText(username)
                ? sysUserMapper.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username))
                : null;
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        boolean superAdmin = isSuperAdmin(user);
        Set<Long> activeRoleIds = sysUserPermissionService.resolveActiveRoleIds(user.getId());
        ConfigUserDTO dto = new ConfigUserDTO();
        dto.setUserId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setRealName(user.getRealName());
        dto.setPasswordHash(user.getPassword());
        dto.setFirstLogin(user.getFirstLoginFlag() != null && user.getFirstLoginFlag() == FIRST_LOGIN_FLAG);
        dto.setStatus(user.getStatus());
        dto.setSuperAdmin(superAdmin);
        dto.setRoleCodes(resolveRoleCodes(activeRoleIds));
        dto.setModuleScopes(superAdmin ? allEnabledModuleCodes() : resolveModuleScopes(activeRoleIds));
        dto.setOrgId(user.getOrgId());
        dto.setDeptId(user.getDeptId());
        dto.setPositionId(user.getPositionId());
        dto.setMobile(user.getMobile());
        dto.setEmail(user.getEmail());
        dto.setAvatar(user.getAvatar());
        return dto;
    }

    @Override
    public void clearFirstLoginFlag(Long userId) {
        requireUser(userId);
        if (sysUserMapper.clearFirstLoginFlag(userId, userId) == 0) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
    }

    @Override
    public void resetPassword(Long userId, PasswordResetCommand command) {
        requireUser(userId);
        // R-007：只能重置为初始口令并置首登标志
        String rawPassword = command != null && StringUtils.hasText(command.initialPassword())
                ? command.initialPassword() : initialPassword;
        if (sysUserMapper.updatePassword(userId, passwordEncoder.encode(rawPassword), FIRST_LOGIN_FLAG, userId) == 0) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
    }

    @Override
    public void updatePassword(Long userId, PasswordUpdateCommand command) {
        requireUser(userId);
        if (command == null || !StringUtils.hasText(command.passwordHash())) {
            throw new BizException(ErrorCode.PARAM_MISSING);
        }
        if (sysUserMapper.updatePasswordHash(userId, command.passwordHash(), userId) == 0) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
    }

    @Override
    public List<ConfigMenuNodeDTO> getUserMenuTree(Long userId) {
        SysUser user = requireUser(userId);
        if (isSuperAdmin(user)) {
            return buildMenuTree(sysMenuMapper.selectAllEnabledMenus());
        }
        Set<Long> activeRoleIds = sysUserPermissionService.resolveActiveRoleIds(userId);
        if (activeRoleIds.isEmpty()) {
            return List.of();
        }
        return buildMenuTree(sysMenuMapper.selectMenusByRoleIds(activeRoleIds));
    }

    @Override
    public List<String> getUserPermissions(Long userId) {
        SysUser user = requireUser(userId);
        if (isSuperAdmin(user)) {
            List<String> codes = sysPermissionMapper.selectEnabledPermCodes();
            return codes == null ? List.of() : codes;
        }
        return new ArrayList<>(sysUserPermissionService.resolveUserPermissions(userId));
    }

    @Override
    public List<String> getUserModuleScopes(Long userId) {
        SysUser user = requireUser(userId);
        if (isSuperAdmin(user)) {
            return allEnabledModuleCodes();
        }
        return resolveModuleScopes(sysUserPermissionService.resolveActiveRoleIds(userId));
    }

    private boolean isSuperAdmin(SysUser user) {
        return user.getSuperAdminFlag() != null && user.getSuperAdminFlag() == SUPER_ADMIN_FLAG;
    }

    /**
     * 启用模块全量，顺序与模块注册排序一致。
     */
    private List<String> allEnabledModuleCodes() {
        List<String> codes = sysRoleMapper.selectEnabledModuleCodes();
        return codes == null ? List.of() : List.copyOf(codes);
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userId == null ? null : sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        return user;
    }

    /**
     * 角色编码：岗位角色在前（令牌主角色），附加角色随后，仅启用中的角色。
     */
    private List<String> resolveRoleCodes(Set<Long> activeRoleIds) {
        if (activeRoleIds.isEmpty()) {
            return List.of();
        }
        Map<Long, String> codes = new LinkedHashMap<>();
        for (SysRole role : sysRoleMapper.selectBatchIds(activeRoleIds)) {
            codes.put(role.getId(), role.getRoleCode());
        }
        List<String> ordered = new ArrayList<>();
        for (Long roleId : activeRoleIds) {
            String code = codes.get(roleId);
            if (code != null) {
                ordered.add(code);
            }
        }
        return ordered;
    }

    private List<String> resolveModuleScopes(Set<Long> activeRoleIds) {
        if (activeRoleIds.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(new LinkedHashSet<>(sysRoleMapper.selectModuleCodesByRoleIds(activeRoleIds)));
    }

    /**
     * 组装菜单树：父节点不在授权集合内时作为根节点返回。
     */
    private List<ConfigMenuNodeDTO> buildMenuTree(List<SysMenuRowVO> rows) {
        Map<Long, ConfigMenuNodeDTO> indexed = new LinkedHashMap<>();
        Map<Long, Long> parentOf = new LinkedHashMap<>();
        for (SysMenuRowVO row : rows) {
            ConfigMenuNodeDTO node = new ConfigMenuNodeDTO();
            node.setId(row.getId());
            node.setModuleCode(row.getModuleCode());
            node.setMenuCode(row.getMenuCode());
            node.setMenuName(row.getMenuName());
            node.setMenuType(row.getMenuType());
            node.setRoutePath(row.getRoutePath());
            node.setComponent(row.getComponent());
            node.setIcon(row.getIcon());
            node.setVisible(row.getVisible());
            node.setBuildStatus(row.getBuildStatus());
            node.setSortNo(row.getSortNo());
            indexed.put(row.getId(), node);
            parentOf.put(row.getId(), row.getParentId());
        }
        List<ConfigMenuNodeDTO> roots = new ArrayList<>();
        for (ConfigMenuNodeDTO node : indexed.values()) {
            Long parentId = parentOf.get(node.getId());
            ConfigMenuNodeDTO parent = parentId == null ? null : indexed.get(parentId);
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }
}
