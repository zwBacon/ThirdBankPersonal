package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.convert.SysPermissionConvert;
import com.target.ydbank.config.org.dto.SysPermissionRoleVO;
import com.target.ydbank.config.org.dto.SysPermissionUpdateDTO;
import com.target.ydbank.config.org.entity.SysPermission;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysMenuMapper;
import com.target.ydbank.config.org.mapper.SysPermissionMapper;
import com.target.ydbank.config.org.support.PermissionCachePublisher;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.junit.jupiter.api.AfterEach;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 权限管理单元测试，覆盖 R-012（权限码由代码定义不可修改）、R-013（停用后网关拦截并刷新版本号）。
 */
@ExtendWith(MockitoExtension.class)
class SysPermissionServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-perm-001";

    private static final Long PERMISSION_ID = 3101L;

    private static final String PERM_CODE = "CONFIG_MENU_CREATE";

    @Mock
    private SysPermissionMapper sysPermissionMapper;

    @Mock
    private SysMenuMapper sysMenuMapper;

    @Mock
    private PermissionCachePublisher permissionCachePublisher;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final SysPermissionConvert sysPermissionConvert = Mappers.getMapper(SysPermissionConvert.class);

    private SysPermissionServiceImpl sysPermissionService;

    @BeforeEach
    void setUp() {
        sysPermissionService = new SysPermissionServiceImpl(sysPermissionMapper, sysMenuMapper, sysPermissionConvert,
                permissionCachePublisher, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        com.target.ydbank.config.support.UserContextHolder.clear();
    }

    @Test
    @DisplayName("R-012 编辑权限：只改名称与分组，权限码与类型保持代码定义值")
    void updateShouldOnlyChangeNameAndGroup() {
        SysPermission existing = permission(OrgStatus.ENABLED);
        when(sysPermissionMapper.selectById(PERMISSION_ID)).thenReturn(existing);
        when(sysPermissionMapper.updateById(any(SysPermission.class))).thenReturn(1);

        SysPermissionUpdateDTO dto = new SysPermissionUpdateDTO();
        dto.setPermName("菜单新增权限");
        dto.setGroupName("菜单维护");
        dto.setVersion(0);

        sysPermissionService.update(PERMISSION_ID, dto, IDEMPOTENT_KEY);

        ArgumentCaptor<SysPermission> captor = ArgumentCaptor.forClass(SysPermission.class);
        verify(sysPermissionMapper).updateById(captor.capture());
        SysPermission saved = captor.getValue();
        assertEquals(PERM_CODE, saved.getPermCode(), "权限码由代码定义，不可修改");
        assertEquals("CREATE", saved.getPermType(), "权限类型来自注解，不可修改");
        assertEquals("菜单新增权限", saved.getPermName());
        assertEquals("菜单维护", saved.getGroupName());
    }

    @Test
    @DisplayName("R-013 停用权限：条件更新置停用并递增权限版本号、发布通知")
    void disableShouldCasUpdateAndBumpVersion() {
        when(sysPermissionMapper.selectById(PERMISSION_ID)).thenReturn(permission(OrgStatus.ENABLED));
        when(sysPermissionMapper.casUpdateStatus(eq(PERMISSION_ID), eq(OrgStatus.ENABLED.name()),
                eq(OrgStatus.DISABLED.name()), any())).thenReturn(1);

        sysPermissionService.disable(PERMISSION_ID, IDEMPOTENT_KEY);

        verify(sysPermissionMapper).casUpdateStatus(eq(PERMISSION_ID), eq(OrgStatus.ENABLED.name()),
                eq(OrgStatus.DISABLED.name()), any());
        verify(permissionCachePublisher).bumpVersion();
    }

    @Test
    @DisplayName("R-013 停用权限：已停用时幂等返回且不重复发布")
    void disableShouldBeIdempotentWhenAlreadyDisabled() {
        when(sysPermissionMapper.selectById(PERMISSION_ID)).thenReturn(permission(OrgStatus.DISABLED));

        sysPermissionService.disable(PERMISSION_ID, IDEMPOTENT_KEY);

        verify(sysPermissionMapper, never()).casUpdateStatus(any(), anyString(), anyString(), any());
        verify(permissionCachePublisher, never()).bumpVersion();
    }

    @Test
    @DisplayName("R-013 停用权限：并发状态冲突时返回乐观锁冲突")
    void disableShouldRejectOnStatusConflict() {
        when(sysPermissionMapper.selectById(PERMISSION_ID)).thenReturn(permission(OrgStatus.ENABLED));
        when(sysPermissionMapper.casUpdateStatus(any(), anyString(), anyString(), any())).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> sysPermissionService.disable(PERMISSION_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
        verify(permissionCachePublisher, never()).bumpVersion();
    }

    @Test
    @DisplayName("R-013 启用权限：条件更新并递增版本号")
    void enableShouldCasUpdateAndBumpVersion() {
        when(sysPermissionMapper.selectById(PERMISSION_ID)).thenReturn(permission(OrgStatus.DISABLED));
        when(sysPermissionMapper.casUpdateStatus(eq(PERMISSION_ID), eq(OrgStatus.DISABLED.name()),
                eq(OrgStatus.ENABLED.name()), any())).thenReturn(1);

        sysPermissionService.enable(PERMISSION_ID, IDEMPOTENT_KEY);

        verify(sysPermissionMapper, times(1)).casUpdateStatus(eq(PERMISSION_ID), eq(OrgStatus.DISABLED.name()),
                eq(OrgStatus.ENABLED.name()), any());
        verify(permissionCachePublisher).bumpVersion();
    }

    @Test
    @DisplayName("权限不存在时返回权限资源不存在")
    void operationsShouldRejectUnknownPermission() {
        when(sysPermissionMapper.selectById(PERMISSION_ID)).thenReturn(null);

        BizException exception = assertThrows(BizException.class,
                () -> sysPermissionService.references(PERMISSION_ID));

        assertEquals(ErrorCode.PERMISSION_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("查看引用角色：返回引用该权限的角色清单")
    void referencesShouldReturnRoles() {
        SysPermissionRoleVO role = new SysPermissionRoleVO();
        role.setRoleId(2201L);
        role.setRoleCode("SYSTEM_ADMIN");
        when(sysPermissionMapper.selectById(PERMISSION_ID)).thenReturn(permission(OrgStatus.ENABLED));
        when(sysPermissionMapper.selectReferencedRoles(PERMISSION_ID)).thenReturn(List.of(role));

        List<SysPermissionRoleVO> roles = sysPermissionService.references(PERMISSION_ID);

        assertEquals(1, roles.size());
        assertEquals("SYSTEM_ADMIN", roles.get(0).getRoleCode());
    }

    private SysPermission permission(OrgStatus status) {
        SysPermission permission = new SysPermission();
        permission.setId(PERMISSION_ID);
        permission.setModuleCode("CONFIG");
        permission.setPermCode(PERM_CODE);
        permission.setPermName("菜单新增");
        permission.setPermType("CREATE");
        permission.setStatus(status.name());
        permission.setVersion(0);
        permission.setDelFlag(0);
        return permission;
    }
}
