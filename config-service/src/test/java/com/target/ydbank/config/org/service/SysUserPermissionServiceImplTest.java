package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.entity.SysRole;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysRoleMapper;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 用户权限并集单元测试，覆盖 R-009（岗位角色权限 ∪ 附加角色权限）与停用角色失效。
 */
@ExtendWith(MockitoExtension.class)
class SysUserPermissionServiceImplTest {

    private static final Long USER_ID = 2401L;

    private static final Long POSITION_ROLE_ID = 2201L;

    private static final Long EXTRA_ROLE_ID = 2202L;

    @Mock
    private SysRoleMapper sysRoleMapper;

    private SysUserPermissionServiceImpl userPermissionService;

    @BeforeEach
    void setUp() {
        userPermissionService = new SysUserPermissionServiceImpl(sysRoleMapper);
    }

    @Test
    @DisplayName("R-009 用户权限为岗位角色权限与附加角色权限的并集，且跨角色去重")
    void resolveShouldMergePositionRoleAndExtraRoles() {
        when(sysRoleMapper.countUserById(USER_ID)).thenReturn(1L);
        when(sysRoleMapper.selectUserPositionRoleId(USER_ID)).thenReturn(POSITION_ROLE_ID);
        when(sysRoleMapper.selectUserExtraRoleIds(USER_ID)).thenReturn(List.of(EXTRA_ROLE_ID));
        when(sysRoleMapper.selectBatchIds(any())).thenReturn(List.of(
                role(POSITION_ROLE_ID, OrgStatus.ENABLED), role(EXTRA_ROLE_ID, OrgStatus.ENABLED)));
        when(sysRoleMapper.selectPermissionCodesByRoleIds(any())).thenReturn(
                List.of("CONFIG_ORG_CREATE", "CONFIG_ORG_QUERY", "CONFIG_ORG_QUERY"));

        Set<String> permissions = userPermissionService.resolveUserPermissions(USER_ID);

        assertEquals(Set.of("CONFIG_ORG_CREATE", "CONFIG_ORG_QUERY"), permissions);
    }

    @Test
    @DisplayName("R-009 停用角色不贡献权限：仅启用的角色参与并集")
    void resolveShouldIgnoreDisabledRole() {
        when(sysRoleMapper.countUserById(USER_ID)).thenReturn(1L);
        when(sysRoleMapper.selectUserPositionRoleId(USER_ID)).thenReturn(POSITION_ROLE_ID);
        when(sysRoleMapper.selectUserExtraRoleIds(USER_ID)).thenReturn(List.of(EXTRA_ROLE_ID));
        when(sysRoleMapper.selectBatchIds(any())).thenReturn(List.of(
                role(POSITION_ROLE_ID, OrgStatus.ENABLED), role(EXTRA_ROLE_ID, OrgStatus.DISABLED)));
        when(sysRoleMapper.selectPermissionCodesByRoleIds(Set.of(POSITION_ROLE_ID)))
                .thenReturn(List.of("CONFIG_ORG_CREATE"));

        Set<String> permissions = userPermissionService.resolveUserPermissions(USER_ID);

        assertEquals(Set.of("CONFIG_ORG_CREATE"), permissions);
    }

    @Test
    @DisplayName("R-009 用户无任何角色时权限为空集")
    void resolveShouldReturnEmptyWhenNoRole() {
        when(sysRoleMapper.countUserById(USER_ID)).thenReturn(1L);
        when(sysRoleMapper.selectUserPositionRoleId(USER_ID)).thenReturn(null);
        when(sysRoleMapper.selectUserExtraRoleIds(USER_ID)).thenReturn(List.of());

        assertTrue(userPermissionService.resolveUserPermissions(USER_ID).isEmpty());
    }

    @Test
    @DisplayName("用户不存在时返回用户不存在错误码")
    void resolveShouldRejectUnknownUser() {
        when(sysRoleMapper.countUserById(USER_ID)).thenReturn(0L);

        BizException exception = assertThrows(BizException.class,
                () -> userPermissionService.resolveUserPermissions(USER_ID));

        assertEquals(ErrorCode.USER_NOT_FOUND.getCode(), exception.getCode());
    }

    private SysRole role(Long roleId, OrgStatus status) {
        SysRole role = new SysRole();
        role.setId(roleId);
        role.setRoleCode("ROLE_" + roleId);
        role.setRoleName("角色" + roleId);
        role.setRoleType("BUSINESS");
        role.setSuperAdminFlag(0);
        role.setStatus(status.name());
        role.setVersion(0);
        role.setDelFlag(0);
        return role;
    }
}
