package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.convert.SysRoleConvert;
import com.target.ydbank.config.org.dto.SysRoleAddDTO;
import com.target.ydbank.config.org.dto.SysRoleGrantDTO;
import com.target.ydbank.config.org.dto.SysRoleUpdateDTO;
import com.target.ydbank.config.org.entity.SysRole;
import com.target.ydbank.config.org.entity.SysRoleMenu;
import com.target.ydbank.config.org.entity.SysRoleModule;
import com.target.ydbank.config.org.entity.SysRolePermission;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysPermissionMapper;
import com.target.ydbank.config.org.mapper.SysRoleMapper;
import com.target.ydbank.config.org.mapper.SysRoleMenuMapper;
import com.target.ydbank.config.org.mapper.SysRoleModuleMapper;
import com.target.ydbank.config.org.mapper.SysRolePermissionMapper;
import com.target.ydbank.config.org.support.PermissionCachePublisher;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 角色管理单元测试，覆盖 R-010（授权以权限码为原子单位、跨页面同码去重）、
 * R-039（授权变更递增权限版本号并触发缓存失效）以及超级管理员角色保护。
 */
@ExtendWith(MockitoExtension.class)
class SysRoleServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-role-001";

    private static final Long ROLE_ID = 2202L;

    private static final String ROLE_CODE = "SYSTEM_ADMIN";

    @Mock
    private SysRoleMapper sysRoleMapper;

    @Mock
    private SysRoleMenuMapper sysRoleMenuMapper;

    @Mock
    private SysRolePermissionMapper sysRolePermissionMapper;

    @Mock
    private SysRoleModuleMapper sysRoleModuleMapper;

    @Mock
    private SysPermissionMapper sysPermissionMapper;

    @Mock
    private PermissionCachePublisher permissionCachePublisher;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final SysRoleConvert sysRoleConvert = Mappers.getMapper(SysRoleConvert.class);

    private SysRoleServiceImpl sysRoleService;

    @BeforeEach
    void setUp() {
        sysRoleService = new SysRoleServiceImpl(sysRoleMapper, sysRoleMenuMapper, sysRolePermissionMapper,
                sysRoleModuleMapper, sysPermissionMapper, sysRoleConvert, permissionCachePublisher, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    @Test
    @DisplayName("角色新增：角色编码重复拒绝新增")
    void addShouldRejectDuplicatedRoleCode() {
        when(sysRoleMapper.countByCode("SYSTEM_ADMIN", 0L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysRoleService.add(roleAddDTO("SYSTEM_ADMIN"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ROLE_CODE_DUPLICATED.getCode(), exception.getCode());
        verify(sysRoleMapper, never()).insert(any(SysRole.class));
    }

    @Test
    @DisplayName("角色修改：角色编码创建后不可修改，超级管理员角色不可编辑")
    void updateShouldIgnoreRoleCodeAndProtectSuperAdmin() {
        SysRole normal = role(ROLE_ID, ROLE_CODE, 0, OrgStatus.ENABLED);
        when(sysRoleMapper.selectById(ROLE_ID)).thenReturn(normal);
        when(sysRoleMapper.updateById(any(SysRole.class))).thenReturn(1);

        SysRoleUpdateDTO dto = new SysRoleUpdateDTO();
        dto.setRoleCode("HACKED_CODE");
        dto.setRoleName("系统管理员（改名）");
        dto.setVersion(1);
        sysRoleService.update(ROLE_ID, dto, IDEMPOTENT_KEY);

        ArgumentCaptor<SysRole> captor = ArgumentCaptor.forClass(SysRole.class);
        verify(sysRoleMapper).updateById(captor.capture());
        assertEquals(ROLE_CODE, captor.getValue().getRoleCode());
        assertEquals("系统管理员（改名）", captor.getValue().getRoleName());

        when(sysRoleMapper.selectById(2201L)).thenReturn(role(2201L, "SUPER_ADMIN", 1, OrgStatus.ENABLED));
        BizException exception = assertThrows(BizException.class,
                () -> sysRoleService.update(2201L, dto, "idem-role-002"));
        assertEquals(ErrorCode.ROLE_SUPER_ADMIN_PROTECTED.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("超级管理员角色不可停用、不可删除、不可授权")
    void superAdminRoleShouldBeProtected() {
        SysRole superAdmin = role(2201L, "SUPER_ADMIN", 1, OrgStatus.ENABLED);
        when(sysRoleMapper.selectById(2201L)).thenReturn(superAdmin);

        assertEquals(ErrorCode.ROLE_SUPER_ADMIN_PROTECTED.getCode(),
                assertThrows(BizException.class, () -> sysRoleService.disable(2201L, IDEMPOTENT_KEY)).getCode());
        assertEquals(ErrorCode.ROLE_SUPER_ADMIN_PROTECTED.getCode(),
                assertThrows(BizException.class, () -> sysRoleService.delete(2201L, IDEMPOTENT_KEY)).getCode());
        assertEquals(ErrorCode.ROLE_SUPER_ADMIN_PROTECTED.getCode(),
                assertThrows(BizException.class,
                        () -> sysRoleService.grant(2201L, new SysRoleGrantDTO(), IDEMPOTENT_KEY)).getCode());
        verify(sysRoleMapper, never()).logicDeleteById(anyLong(), any());
        verify(permissionCachePublisher, never()).evictRole(anyString());
    }

    @Test
    @DisplayName("R-010 授权：重复与空白权限码按原子单位去重后入库")
    void grantShouldDeduplicatePermissionCodes() {
        when(sysRoleMapper.selectById(ROLE_ID)).thenReturn(role(ROLE_ID, ROLE_CODE, 0, OrgStatus.ENABLED));
        when(sysRoleMapper.countMenusByIds(List.of(3004L, 3005L))).thenReturn(2L);
        when(sysRoleMapper.countPermissionsByCodes(Set.of("CONFIG_ORG_CREATE", "CONFIG_ORG_QUERY"))).thenReturn(2L);
        when(sysRoleMapper.countModulesByCodes(Set.of("CONFIG"))).thenReturn(1L);
        when(sysRoleMapper.selectPermissionIdsByCodes(Set.of("CONFIG_ORG_CREATE", "CONFIG_ORG_QUERY")))
                .thenReturn(List.of(11L, 12L));

        SysRoleGrantDTO dto = new SysRoleGrantDTO();
        dto.setMenuIds(List.of(3004L, 3005L, 3004L));
        dto.setPermissionCodes(List.of("CONFIG_ORG_CREATE", "CONFIG_ORG_CREATE", " CONFIG_ORG_QUERY ", " "));
        dto.setModuleCodes(List.of("CONFIG", "CONFIG"));
        sysRoleService.grant(ROLE_ID, dto, IDEMPOTENT_KEY);

        verify(sysRoleMapper).countMenusByIds(List.of(3004L, 3005L));
        verify(sysRoleMapper).countPermissionsByCodes(Set.of("CONFIG_ORG_CREATE", "CONFIG_ORG_QUERY"));
        verify(sysRoleMenuMapper, times(2)).insert(any(SysRoleMenu.class));
        verify(sysRolePermissionMapper, times(2)).insert(any(SysRolePermission.class));
        verify(sysRoleModuleMapper, times(1)).insert(any(SysRoleModule.class));
    }

    @Test
    @DisplayName("R-039 授权变更：刷新角色授权缓存并递增权限版本号")
    void grantShouldRefreshPermissionCache() {
        when(sysRoleMapper.selectById(ROLE_ID)).thenReturn(role(ROLE_ID, ROLE_CODE, 0, OrgStatus.ENABLED));
        when(sysRoleMapper.countPermissionsByCodes(Set.of("CONFIG_ORG_CREATE"))).thenReturn(1L);
        when(sysRoleMapper.selectPermissionIdsByCodes(Set.of("CONFIG_ORG_CREATE"))).thenReturn(List.of(11L));
        when(sysRoleMapper.selectPermissionCodesByRoleId(ROLE_ID)).thenReturn(List.of("CONFIG_ORG_CREATE"));

        SysRoleGrantDTO dto = new SysRoleGrantDTO();
        dto.setPermissionCodes(List.of("CONFIG_ORG_CREATE"));
        sysRoleService.grant(ROLE_ID, dto, IDEMPOTENT_KEY);

        verify(permissionCachePublisher).publishRolePermissions(ROLE_CODE, List.of("CONFIG_ORG_CREATE"));
    }

    @Test
    @DisplayName("R-039 角色停用：条件更新后移除角色授权缓存")
    void disableShouldEvictRoleCache() {
        when(sysRoleMapper.selectById(ROLE_ID)).thenReturn(role(ROLE_ID, ROLE_CODE, 0, OrgStatus.ENABLED));
        when(sysRoleMapper.casUpdateStatus(ROLE_ID, OrgStatus.ENABLED.name(), OrgStatus.DISABLED.name(), null))
                .thenReturn(1);

        sysRoleService.disable(ROLE_ID, IDEMPOTENT_KEY);

        verify(sysRoleMapper).casUpdateStatus(ROLE_ID, OrgStatus.ENABLED.name(), OrgStatus.DISABLED.name(), null);
        verify(permissionCachePublisher).evictRole(ROLE_CODE);
    }

    @Test
    @DisplayName("R-039 角色启用：条件更新后重新发布角色授权缓存")
    void enableShouldPublishRoleCache() {
        SysRole disabled = role(ROLE_ID, ROLE_CODE, 0, OrgStatus.DISABLED);
        when(sysRoleMapper.selectById(ROLE_ID)).thenReturn(disabled);
        when(sysRoleMapper.casUpdateStatus(ROLE_ID, OrgStatus.DISABLED.name(), OrgStatus.ENABLED.name(), null))
                .thenReturn(1);
        when(sysRoleMapper.selectPermissionCodesByRoleId(ROLE_ID)).thenReturn(List.of("CONFIG_ORG_QUERY"));

        sysRoleService.enable(ROLE_ID, IDEMPOTENT_KEY);

        verify(permissionCachePublisher).publishRolePermissions(ROLE_CODE, List.of("CONFIG_ORG_QUERY"));
    }

    @Test
    @DisplayName("角色删除：被岗位或用户引用时拒绝删除")
    void deleteShouldRejectWhenReferenced() {
        when(sysRoleMapper.selectById(ROLE_ID)).thenReturn(role(ROLE_ID, ROLE_CODE, 0, OrgStatus.ENABLED));
        when(sysRoleMapper.countPositions(ROLE_ID)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysRoleService.delete(ROLE_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ROLE_REFERENCED.getCode(), exception.getCode());
        verify(sysRoleMapper, never()).logicDeleteById(eq(ROLE_ID), any());
    }

    @Test
    @DisplayName("角色删除：无引用时逻辑删除并移除缓存")
    void deleteShouldLogicDeleteAndEvictCache() {
        when(sysRoleMapper.selectById(ROLE_ID)).thenReturn(role(ROLE_ID, ROLE_CODE, 0, OrgStatus.ENABLED));
        when(sysRoleMapper.countPositions(ROLE_ID)).thenReturn(0L);
        when(sysRoleMapper.countUsers(ROLE_ID)).thenReturn(0L);
        when(sysRoleMapper.countUserRoleRefs(ROLE_ID)).thenReturn(0L);
        when(sysRoleMapper.logicDeleteById(ROLE_ID, null)).thenReturn(1);

        sysRoleService.delete(ROLE_ID, IDEMPOTENT_KEY);

        verify(sysRoleMapper).logicDeleteById(ROLE_ID, null);
        verify(permissionCachePublisher).evictRole(ROLE_CODE);
    }

    @Test
    @DisplayName("角色详情：返回页面可见、接口权限与模块范围三部分授权")
    void detailShouldContainGrants() {
        when(sysRoleMapper.selectById(ROLE_ID)).thenReturn(role(ROLE_ID, ROLE_CODE, 0, OrgStatus.ENABLED));
        when(sysRoleMenuMapper.selectMenuIdsByRoleId(ROLE_ID)).thenReturn(List.of(3004L, 3004L, 3005L));
        when(sysRoleMapper.selectPermissionCodesByRoleId(ROLE_ID)).thenReturn(List.of("CONFIG_ORG_QUERY"));
        when(sysRoleModuleMapper.selectModuleCodesByRoleId(ROLE_ID)).thenReturn(List.of("CONFIG"));

        var detail = sysRoleService.getDetail(ROLE_ID);

        assertNotNull(detail);
        assertEquals(List.of(3004L, 3005L), detail.getMenuIds());
        assertEquals(List.of("CONFIG_ORG_QUERY"), detail.getPermissionCodes());
        assertEquals(List.of("CONFIG"), detail.getModuleCodes());
        assertEquals(ROLE_CODE, detail.getRoleCode());
    }

    private SysRole role(Long roleId, String roleCode, int superAdminFlag, OrgStatus status) {
        SysRole role = new SysRole();
        role.setId(roleId);
        role.setRoleCode(roleCode);
        role.setRoleName("角色" + roleId);
        role.setRoleType("BUSINESS");
        role.setSuperAdminFlag(superAdminFlag);
        role.setStatus(status.name());
        role.setVersion(0);
        role.setDelFlag(0);
        return role;
    }

    private SysRoleAddDTO roleAddDTO(String roleCode) {
        SysRoleAddDTO dto = new SysRoleAddDTO();
        dto.setRoleCode(roleCode);
        dto.setRoleName("测试角色");
        return dto;
    }
}
