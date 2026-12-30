package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.convert.SysUserConvert;
import com.target.ydbank.config.org.dto.SysUserAddDTO;
import com.target.ydbank.config.org.entity.SysDept;
import com.target.ydbank.config.org.entity.SysOrg;
import com.target.ydbank.config.org.entity.SysPosition;
import com.target.ydbank.config.org.entity.SysRole;
import com.target.ydbank.config.org.entity.SysUser;
import com.target.ydbank.config.org.entity.SysUserRole;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysDeptMapper;
import com.target.ydbank.config.org.mapper.SysOrgMapper;
import com.target.ydbank.config.org.mapper.SysPositionMapper;
import com.target.ydbank.config.org.mapper.SysRoleMapper;
import com.target.ydbank.config.org.mapper.SysUserMapper;
import com.target.ydbank.config.org.mapper.SysUserRoleMapper;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户管理单元测试，覆盖 R-005（超管跨机构、非超管同机构同部门新增）、
 * R-007（密码只能重置为初始口令并置首登标志）、R-008（停用前须完成在途审批交接）。
 */
@ExtendWith(MockitoExtension.class)
class SysUserServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-user-001";

    private static final String INITIAL_PASSWORD = "Ydbank@123456";

    private static final Long OPERATOR_ID = 2501L;

    private static final Long ORG_A = 2001L;

    private static final Long ORG_B = 2002L;

    private static final Long DEPT_A = 2101L;

    private static final Long DEPT_B = 2102L;

    private static final Long POSITION_A = 2301L;

    private static final Long POSITION_B = 2302L;

    private static final Long ROLE_SYSTEM_ADMIN = 2201L;

    private static final Long ROLE_OPERATOR_EXTRA = 2209L;

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private SysUserRoleMapper sysUserRoleMapper;

    @Mock
    private SysOrgMapper sysOrgMapper;

    @Mock
    private SysDeptMapper sysDeptMapper;

    @Mock
    private SysPositionMapper sysPositionMapper;

    @Mock
    private SysRoleMapper sysRoleMapper;

    @Mock
    private SysUserPermissionService sysUserPermissionService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final SysUserConvert sysUserConvert = Mappers.getMapper(SysUserConvert.class);

    private SysUserServiceImpl sysUserService;

    @BeforeEach
    void setUp() {
        sysUserService = new SysUserServiceImpl(sysUserMapper, sysUserRoleMapper, sysOrgMapper, sysDeptMapper,
                sysPositionMapper, sysRoleMapper, sysUserConvert, sysUserPermissionService, redisTemplate,
                INITIAL_PASSWORD);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        UserContextHolder.set(OPERATOR_ID);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    // ==================== R-005 新增用户的范围控制 ====================

    @Test
    @DisplayName("R-005 超级管理员可跨机构新增用户，岗位角色由岗位带出")
    void superAdminShouldCreateUserAcrossOrg() {
        when(sysUserMapper.selectById(OPERATOR_ID)).thenReturn(
                operator(OPERATOR_ID, 1, ORG_A, DEPT_A));
        when(sysUserMapper.countByUsername("zhangsan", 0L)).thenReturn(0L);
        when(sysOrgMapper.selectById(ORG_B)).thenReturn(org(ORG_B));
        when(sysDeptMapper.selectById(DEPT_B)).thenReturn(dept(DEPT_B, ORG_B));
        when(sysPositionMapper.selectById(POSITION_B)).thenReturn(position(POSITION_B, ORG_B, DEPT_B, 2202L));

        sysUserService.add(userAddDTO("zhangsan", ORG_B, DEPT_B, POSITION_B), IDEMPOTENT_KEY);

        ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
        verify(sysUserMapper).insert(captor.capture());
        SysUser saved = captor.getValue();
        assertEquals(ORG_B, saved.getOrgId());
        assertEquals(DEPT_B, saved.getDeptId());
        assertEquals(2202L, saved.getRoleId());
        assertEquals(1, saved.getFirstLoginFlag().intValue());
        assertEquals(0, saved.getSuperAdminFlag().intValue());
        assertEquals(OrgStatus.ENABLED.name(), saved.getStatus());
        assertTrue(saved.getPassword().startsWith("$2"), "初始口令必须以 BCrypt 哈希存储");
    }

    @Test
    @DisplayName("R-005 非超管新增：机构与部门锁定为操作人所属，忽略请求传入值")
    void systemAdminShouldLockOrgAndDept() {
        when(sysUserMapper.selectById(OPERATOR_ID)).thenReturn(operator(OPERATOR_ID, 0, ORG_A, DEPT_A));
        when(sysUserPermissionService.resolveActiveRoleIds(OPERATOR_ID)).thenReturn(Set.of(ROLE_SYSTEM_ADMIN));
        when(sysRoleMapper.selectBatchIds(Set.of(ROLE_SYSTEM_ADMIN)))
                .thenReturn(List.of(role(ROLE_SYSTEM_ADMIN, "SYSTEM_ADMIN")));
        when(sysUserMapper.countByUsername("lisi", 0L)).thenReturn(0L);
        when(sysOrgMapper.selectById(ORG_A)).thenReturn(org(ORG_A));
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, ORG_A));
        when(sysPositionMapper.selectById(POSITION_A)).thenReturn(position(POSITION_A, ORG_A, DEPT_A, 2202L));

        sysUserService.add(userAddDTO("lisi", ORG_B, DEPT_B, POSITION_A), IDEMPOTENT_KEY);

        ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
        verify(sysUserMapper).insert(captor.capture());
        assertEquals(ORG_A, captor.getValue().getOrgId());
        assertEquals(DEPT_A, captor.getValue().getDeptId());
        verify(sysOrgMapper, never()).selectById(ORG_B);
    }

    @Test
    @DisplayName("R-005 非超管新增：无法在他人部门下建用户，机构部门锁定后四要素不一致即拒绝")
    void systemAdminShouldRejectPositionOutsideDept() {
        when(sysUserMapper.selectById(OPERATOR_ID)).thenReturn(operator(OPERATOR_ID, 0, ORG_A, DEPT_A));
        when(sysUserPermissionService.resolveActiveRoleIds(OPERATOR_ID)).thenReturn(Set.of(ROLE_SYSTEM_ADMIN));
        when(sysRoleMapper.selectBatchIds(Set.of(ROLE_SYSTEM_ADMIN)))
                .thenReturn(List.of(role(ROLE_SYSTEM_ADMIN, "SYSTEM_ADMIN")));
        when(sysOrgMapper.selectById(ORG_A)).thenReturn(org(ORG_A));
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, ORG_A));
        when(sysPositionMapper.selectById(POSITION_B)).thenReturn(position(POSITION_B, ORG_B, DEPT_B, 2202L));

        BizException exception = assertThrows(BizException.class,
                () -> sysUserService.add(userAddDTO("lisi", ORG_B, DEPT_B, POSITION_B), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.USER_ORG_DEPT_POSITION_MISMATCH.getCode(), exception.getCode());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("R-005 非超管新增：操作人不具备系统管理员角色时拒绝")
    void nonSystemAdminShouldNotCreateUser() {
        when(sysUserMapper.selectById(OPERATOR_ID)).thenReturn(operator(OPERATOR_ID, 0, ORG_A, DEPT_A));
        when(sysUserPermissionService.resolveActiveRoleIds(OPERATOR_ID)).thenReturn(Set.of(ROLE_OPERATOR_EXTRA));
        when(sysRoleMapper.selectBatchIds(Set.of(ROLE_OPERATOR_EXTRA)))
                .thenReturn(List.of(role(ROLE_OPERATOR_EXTRA, "BUSINESS_USER")));

        BizException exception = assertThrows(BizException.class,
                () -> sysUserService.add(userAddDTO("wangwu", ORG_A, DEPT_A, POSITION_A), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.GRANT_DENIED.getCode(), exception.getCode());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("R-005 缺少操作人身份时拒绝新增")
    void missingOperatorShouldNotCreateUser() {
        UserContextHolder.clear();

        BizException exception = assertThrows(BizException.class,
                () -> sysUserService.add(userAddDTO("zhaoliu", ORG_A, DEPT_A, POSITION_A), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.GRANT_DENIED.getCode(), exception.getCode());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("新增用户：用户名重复拒绝")
    void addShouldRejectDuplicatedUsername() {
        when(sysUserMapper.selectById(OPERATOR_ID)).thenReturn(operator(OPERATOR_ID, 1, ORG_A, DEPT_A));
        when(sysUserMapper.countByUsername("zhangsan", 0L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysUserService.add(userAddDTO("zhangsan", ORG_A, DEPT_A, POSITION_A), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.USERNAME_DUPLICATED.getCode(), exception.getCode());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("新增用户：附加角色不存在时拒绝")
    void addShouldRejectUnknownExtraRole() {
        when(sysUserMapper.selectById(OPERATOR_ID)).thenReturn(operator(OPERATOR_ID, 1, ORG_A, DEPT_A));
        when(sysUserMapper.countByUsername("zhangsan", 0L)).thenReturn(0L);
        when(sysOrgMapper.selectById(ORG_A)).thenReturn(org(ORG_A));
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, ORG_A));
        when(sysPositionMapper.selectById(POSITION_A)).thenReturn(position(POSITION_A, ORG_A, DEPT_A, 2202L));
        when(sysRoleMapper.selectBatchIds(List.of(ROLE_OPERATOR_EXTRA))).thenReturn(List.of());

        SysUserAddDTO dto = userAddDTO("zhangsan", ORG_A, DEPT_A, POSITION_A);
        dto.setExtraRoleIds(List.of(ROLE_OPERATOR_EXTRA));

        BizException exception = assertThrows(BizException.class,
                () -> sysUserService.add(dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ROLE_NOT_FOUND.getCode(), exception.getCode());
    }

    // ==================== R-007 密码只能重置为初始口令并置首登标志 ====================

    @Test
    @DisplayName("R-007 重置密码：写入初始口令 BCrypt 哈希并置首登标志")
    void resetPasswordShouldUseInitialPasswordAndSetFirstLogin() {
        when(sysUserMapper.selectById(2502L)).thenReturn(user(2502L));
        when(sysUserMapper.updatePassword(eq(2502L), anyString(), eq(1), any())).thenReturn(1);

        sysUserService.resetPassword(2502L, IDEMPOTENT_KEY);

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(sysUserMapper).updatePassword(eq(2502L), hashCaptor.capture(), eq(1), eq(OPERATOR_ID));
        assertTrue(hashCaptor.getValue().startsWith("$2"), "密码必须以 BCrypt 哈希存储");
        assertTrue(new BCryptPasswordEncoder().matches(INITIAL_PASSWORD, hashCaptor.getValue()),
                "哈希必须对应配置的初始口令");
        verify(sysUserMapper, never()).updatePasswordHash(any(), any(), any());
    }

    @Test
    @DisplayName("R-007 重置密码：用户不存在时返回用户不存在")
    void resetPasswordShouldRejectUnknownUser() {
        when(sysUserMapper.selectById(2502L)).thenReturn(null);

        BizException exception = assertThrows(BizException.class,
                () -> sysUserService.resetPassword(2502L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.USER_NOT_FOUND.getCode(), exception.getCode());
        verify(sysUserMapper, never()).updatePassword(any(), any(), any(), any());
    }

    // ==================== R-008 停用前须完成在途审批任务交接 ====================

    @Test
    @DisplayName("R-008 停用：存在在途审批任务时拒绝停用")
    void disableShouldRejectWhenPendingApprovalTasksExist() {
        when(sysUserMapper.selectById(2502L)).thenReturn(user(2502L));
        when(sysUserMapper.countPendingApprovalTasks(2502L)).thenReturn(2L);

        BizException exception = assertThrows(BizException.class,
                () -> sysUserService.disable(2502L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.USER_HANDOVER_PENDING.getCode(), exception.getCode());
        verify(sysUserMapper, never()).casUpdateStatus(any(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("R-008 停用：在途审批任务已交接后条件更新为停用")
    void disableShouldCasUpdateWhenNoPendingTask() {
        when(sysUserMapper.selectById(2502L)).thenReturn(user(2502L));
        when(sysUserMapper.countPendingApprovalTasks(2502L)).thenReturn(0L);
        when(sysUserMapper.casUpdateStatus(2502L, OrgStatus.ENABLED.name(), OrgStatus.DISABLED.name(), OPERATOR_ID))
                .thenReturn(1);

        sysUserService.disable(2502L, IDEMPOTENT_KEY);

        verify(sysUserMapper).casUpdateStatus(2502L, OrgStatus.ENABLED.name(), OrgStatus.DISABLED.name(),
                OPERATOR_ID);
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, 3L})
    @DisplayName("R-008 离岗交接检查：返回在途审批任务数")
    void countPendingApprovalTasksShouldReturnMapperCount(long expected) {
        when(sysUserMapper.selectById(2502L)).thenReturn(user(2502L));
        when(sysUserMapper.countPendingApprovalTasks(2502L)).thenReturn(expected);

        assertEquals(expected, sysUserService.countPendingApprovalTasks(2502L));
    }

    private SysUser user(Long userId) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setUsername("user" + userId);
        user.setRealName("用户" + userId);
        user.setPassword("$2a$10$existing");
        user.setOrgId(ORG_A);
        user.setDeptId(DEPT_A);
        user.setPositionId(POSITION_A);
        user.setRoleId(ROLE_SYSTEM_ADMIN);
        user.setStatus(OrgStatus.ENABLED.name());
        user.setFirstLoginFlag(0);
        user.setSuperAdminFlag(0);
        user.setApprovalEnabled(0);
        user.setVersion(0);
        user.setDelFlag(0);
        return user;
    }

    private SysUser operator(Long operatorId, int superAdminFlag, Long orgId, Long deptId) {
        SysUser operator = user(operatorId);
        operator.setSuperAdminFlag(superAdminFlag);
        operator.setOrgId(orgId);
        operator.setDeptId(deptId);
        return operator;
    }

    private SysOrg org(Long orgId) {
        SysOrg org = new SysOrg();
        org.setId(orgId);
        org.setOrgCode("ORG_" + orgId);
        org.setOrgName("机构" + orgId);
        org.setOrgType("INTERNAL");
        org.setOrgPath("/" + orgId);
        org.setOrgLevel(1);
        org.setStatus(OrgStatus.ENABLED.name());
        org.setDelFlag(0);
        return org;
    }

    private SysDept dept(Long deptId, Long orgId) {
        SysDept dept = new SysDept();
        dept.setId(deptId);
        dept.setDeptCode("DEPT_" + deptId);
        dept.setDeptName("部门" + deptId);
        dept.setOrgId(orgId);
        dept.setStatus(OrgStatus.ENABLED.name());
        dept.setDelFlag(0);
        return dept;
    }

    private SysPosition position(Long positionId, Long orgId, Long deptId, Long roleId) {
        SysPosition position = new SysPosition();
        position.setId(positionId);
        position.setPositionCode("POS_" + positionId);
        position.setPositionName("岗位" + positionId);
        position.setOrgId(orgId);
        position.setDeptId(deptId);
        position.setRoleId(roleId);
        position.setStatus(OrgStatus.ENABLED.name());
        position.setDelFlag(0);
        return position;
    }

    private SysRole role(Long roleId, String roleCode) {
        SysRole role = new SysRole();
        role.setId(roleId);
        role.setRoleCode(roleCode);
        role.setRoleName("角色" + roleId);
        role.setStatus(OrgStatus.ENABLED.name());
        role.setDelFlag(0);
        return role;
    }

    private SysUserAddDTO userAddDTO(String username, Long orgId, Long deptId, Long positionId) {
        SysUserAddDTO dto = new SysUserAddDTO();
        dto.setUsername(username);
        dto.setRealName("测试用户");
        dto.setOrgId(orgId);
        dto.setDeptId(deptId);
        dto.setPositionId(positionId);
        return dto;
    }

    @Test
    @DisplayName("新增用户：检测附加角色写入用户名下")
    void addShouldPersistExtraRoles() {
        when(sysUserMapper.selectById(OPERATOR_ID)).thenReturn(operator(OPERATOR_ID, 1, ORG_A, DEPT_A));
        when(sysUserMapper.countByUsername("zhangsan", 0L)).thenReturn(0L);
        when(sysOrgMapper.selectById(ORG_A)).thenReturn(org(ORG_A));
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, ORG_A));
        when(sysPositionMapper.selectById(POSITION_A)).thenReturn(position(POSITION_A, ORG_A, DEPT_A, 2202L));
        when(sysRoleMapper.selectBatchIds(List.of(ROLE_OPERATOR_EXTRA)))
                .thenReturn(List.of(role(ROLE_OPERATOR_EXTRA, "AUDITOR")));

        SysUserAddDTO dto = userAddDTO("zhangsan", ORG_A, DEPT_A, POSITION_A);
        dto.setExtraRoleIds(List.of(ROLE_OPERATOR_EXTRA, ROLE_OPERATOR_EXTRA));

        Long userId = sysUserService.add(dto, IDEMPOTENT_KEY);

        assertNotNull(userId);
        verify(sysUserRoleMapper).insert(any(SysUserRole.class));
        verify(sysUserRoleMapper).logicDeleteByUserId(eq(userId), eq(OPERATOR_ID));
    }
}
