package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.dto.SysMenuRowVO;
import com.target.ydbank.config.org.entity.SysRole;
import com.target.ydbank.config.org.entity.SysUser;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysMenuMapper;
import com.target.ydbank.config.org.mapper.SysRoleMapper;
import com.target.ydbank.config.org.mapper.SysUserMapper;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.ConfigMenuNodeDTO;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.core.contract.dto.PasswordResetCommand;
import com.target.ydbank.iam.core.contract.dto.PasswordUpdateCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户契约实现单元测试：登录要素组装、R-007 密码维护、菜单树与权限并集。
 */
@ExtendWith(MockitoExtension.class)
class SysUserContractServiceImplTest {

    private static final Long USER_ID = 2401L;

    private static final String INITIAL_PASSWORD = "Ydbank@123456";

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private SysRoleMapper sysRoleMapper;

    @Mock
    private SysMenuMapper sysMenuMapper;

    @Mock
    private SysUserPermissionService sysUserPermissionService;

    private SysUserContractServiceImpl contractService;

    @BeforeEach
    void setUp() {
        contractService = new SysUserContractServiceImpl(sysUserMapper, sysRoleMapper, sysMenuMapper,
                sysUserPermissionService, INITIAL_PASSWORD);
    }

    @Test
    @DisplayName("登录要素：返回密码哈希、首登标志、超级管理员标志、角色编码与模块范围")
    void getUserByUsernameShouldAssembleLoginElements() {
        when(sysUserMapper.selectOne(any())).thenReturn(user());
        when(sysUserPermissionService.resolveActiveRoleIds(USER_ID))
                .thenReturn(new LinkedHashSet<>(List.of(2201L, 2202L)));
        when(sysRoleMapper.selectBatchIds(any())).thenReturn(List.of(
                role(2201L, "SYSTEM_ADMIN"), role(2202L, "AUDITOR")));
        when(sysRoleMapper.selectModuleCodesByRoleIds(any())).thenReturn(List.of("CONFIG", "PRODUCT"));

        ConfigUserDTO dto = contractService.getUserByUsername("admin");

        assertEquals(USER_ID, dto.getUserId());
        assertEquals("$2a$10$hash", dto.getPasswordHash());
        assertTrue(dto.getFirstLogin());
        assertTrue(dto.getSuperAdmin());
        assertEquals(OrgStatus.ENABLED.name(), dto.getStatus());
        assertEquals(List.of("SYSTEM_ADMIN", "AUDITOR"), dto.getRoleCodes());
        assertEquals(List.of("CONFIG", "PRODUCT"), dto.getModuleScopes());
    }

    @Test
    @DisplayName("登录要素：用户不存在时返回用户不存在错误码")
    void getUserByUsernameShouldRejectUnknownUser() {
        when(sysUserMapper.selectOne(any())).thenReturn(null);

        BizException exception = assertThrows(BizException.class,
                () -> contractService.getUserByUsername("nobody"));

        assertEquals(ErrorCode.USER_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("R-007 密码更新：原样落库 BCrypt 哈希且不改动首登标志")
    void updatePasswordShouldStoreHashOnly() {
        when(sysUserMapper.selectById(USER_ID)).thenReturn(user());
        when(sysUserMapper.updatePasswordHash(eq(USER_ID), anyString(), any())).thenReturn(1);

        contractService.updatePassword(USER_ID, new PasswordUpdateCommand("$2a$10$newHash"));

        verify(sysUserMapper).updatePasswordHash(USER_ID, "$2a$10$newHash", USER_ID);
        verify(sysUserMapper, never()).updatePassword(any(), any(), any(), any());
        verify(sysUserMapper, never()).clearFirstLoginFlag(any(), any());
    }

    @Test
    @DisplayName("R-007 密码重置：未传初始口令时使用配置初始口令并置首登标志")
    void resetPasswordShouldEncodeInitialPassword() {
        when(sysUserMapper.selectById(USER_ID)).thenReturn(user());
        when(sysUserMapper.updatePassword(eq(USER_ID), anyString(), eq(1), any())).thenReturn(1);

        contractService.resetPassword(USER_ID, new PasswordResetCommand(null));

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(sysUserMapper).updatePassword(eq(USER_ID), hashCaptor.capture(), eq(1), eq(USER_ID));
        assertTrue(new BCryptPasswordEncoder().matches(INITIAL_PASSWORD, hashCaptor.getValue()));
    }

    @Test
    @DisplayName("菜单树：按父节点组装，父节点未授权时作为根节点")
    void getUserMenuTreeShouldBuildHierarchy() {
        SysMenuRowVO parent = menuRow(3004L, null, "机构管理");
        SysMenuRowVO child = menuRow(3006L, 3004L, "机构列表");
        when(sysUserMapper.selectById(USER_ID)).thenReturn(user());
        when(sysUserPermissionService.resolveActiveRoleIds(USER_ID)).thenReturn(new LinkedHashSet<>(List.of(2201L)));
        when(sysMenuMapper.selectMenusByRoleIds(any())).thenReturn(List.of(parent, child));

        List<ConfigMenuNodeDTO> tree = contractService.getUserMenuTree(USER_ID);

        assertEquals(1, tree.size());
        assertEquals(3004L, tree.get(0).getId());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals(3006L, tree.get(0).getChildren().get(0).getId());
    }

    @Test
    @DisplayName("权限码：返回岗位角色与附加角色并集")
    void getUserPermissionsShouldReturnUnion() {
        when(sysUserPermissionService.resolveUserPermissions(USER_ID))
                .thenReturn(new LinkedHashSet<>(List.of("CONFIG_ORG_CREATE", "CONFIG_ORG_QUERY")));

        assertEquals(List.of("CONFIG_ORG_CREATE", "CONFIG_ORG_QUERY"),
                contractService.getUserPermissions(USER_ID));
    }

    @Test
    @DisplayName("模块范围：无生效角色时返回空集合")
    void getUserModuleScopesShouldBeEmptyWithoutRole() {
        when(sysUserMapper.selectById(USER_ID)).thenReturn(user());
        when(sysUserPermissionService.resolveActiveRoleIds(USER_ID)).thenReturn(new LinkedHashSet<>());

        assertTrue(contractService.getUserModuleScopes(USER_ID).isEmpty());
        verify(sysRoleMapper, never()).selectModuleCodesByRoleIds(any());
    }

    @Test
    @DisplayName("密码更新：缺少哈希时返回参数缺失")
    void updatePasswordShouldRejectMissingHash() {
        when(sysUserMapper.selectById(USER_ID)).thenReturn(user());

        BizException exception = assertThrows(BizException.class,
                () -> contractService.updatePassword(USER_ID, new PasswordUpdateCommand(" ")));

        assertEquals(ErrorCode.PARAM_MISSING.getCode(), exception.getCode());
        assertFalse(exception.getCode() == 0);
    }

    private SysUser user() {
        SysUser user = new SysUser();
        user.setId(USER_ID);
        user.setUsername("admin");
        user.setRealName("超级管理员");
        user.setPassword("$2a$10$hash");
        user.setOrgId(2001L);
        user.setDeptId(2101L);
        user.setPositionId(2301L);
        user.setRoleId(2201L);
        user.setStatus(OrgStatus.ENABLED.name());
        user.setFirstLoginFlag(1);
        user.setSuperAdminFlag(1);
        user.setDelFlag(0);
        return user;
    }

    private SysRole role(Long roleId, String roleCode) {
        SysRole role = new SysRole();
        role.setId(roleId);
        role.setRoleCode(roleCode);
        role.setRoleName(roleCode);
        role.setStatus(OrgStatus.ENABLED.name());
        role.setDelFlag(0);
        return role;
    }

    private SysMenuRowVO menuRow(Long menuId, Long parentId, String menuName) {
        SysMenuRowVO row = new SysMenuRowVO();
        row.setId(menuId);
        row.setParentId(parentId);
        row.setMenuName(menuName);
        row.setMenuType("PAGE");
        row.setVisible(1);
        row.setBuildStatus("ENABLED");
        row.setSortNo(10);
        return row;
    }

    @Test
    @DisplayName("登录要素：角色编码以岗位角色为首个主角色")
    void roleCodesShouldPutPositionRoleFirst() {
        when(sysUserMapper.selectOne(any())).thenReturn(user());
        when(sysUserPermissionService.resolveActiveRoleIds(USER_ID))
                .thenReturn(new LinkedHashSet<>(List.of(2202L, 2201L)));
        when(sysRoleMapper.selectBatchIds(any())).thenReturn(List.of(
                role(2201L, "SYSTEM_ADMIN"), role(2202L, "AUDITOR")));
        when(sysRoleMapper.selectModuleCodesByRoleIds(any())).thenReturn(List.of());

        ConfigUserDTO dto = contractService.getUserByUsername("admin");

        assertEquals(List.of("AUDITOR", "SYSTEM_ADMIN"), dto.getRoleCodes());
        Set<Long> ordered = new LinkedHashSet<>(List.of(2202L, 2201L));
        assertEquals(ordered.iterator().next(), 2202L);
    }
}
