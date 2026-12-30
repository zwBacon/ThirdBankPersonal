package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.entity.SysRole;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysRoleMapper;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 用户权限并集计算实现：岗位角色与附加角色取并集，仅启用中的角色生效。
 */
@Service
public class SysUserPermissionServiceImpl implements SysUserPermissionService {

    private final SysRoleMapper sysRoleMapper;

    public SysUserPermissionServiceImpl(SysRoleMapper sysRoleMapper) {
        this.sysRoleMapper = sysRoleMapper;
    }

    @Override
    public Set<String> resolveUserPermissions(Long userId) {
        Set<Long> activeRoleIds = resolveActiveRoleIds(userId);
        if (activeRoleIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        return new LinkedHashSet<>(sysRoleMapper.selectPermissionCodesByRoleIds(activeRoleIds));
    }

    @Override
    public Set<Long> resolveActiveRoleIds(Long userId) {
        requireUser(userId);
        Set<Long> roleIds = new LinkedHashSet<>();
        Long positionRoleId = sysRoleMapper.selectUserPositionRoleId(userId);
        if (positionRoleId != null) {
            roleIds.add(positionRoleId);
        }
        List<Long> extraRoleIds = sysRoleMapper.selectUserExtraRoleIds(userId);
        if (extraRoleIds != null) {
            roleIds.addAll(extraRoleIds);
        }
        if (roleIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        // 角色停用后其关联用户立即失去该角色权限，故仅保留启用中的角色
        Set<Long> activeRoleIds = new LinkedHashSet<>();
        for (SysRole role : sysRoleMapper.selectBatchIds(roleIds)) {
            if (OrgStatus.ENABLED.name().equals(role.getStatus())) {
                activeRoleIds.add(role.getId());
            }
        }
        return activeRoleIds;
    }

    private void requireUser(Long userId) {
        if (userId == null) {
            throw new BizException(ErrorCode.PARAM_MISSING);
        }
        if (sysRoleMapper.countUserById(userId) == 0) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
    }
}
