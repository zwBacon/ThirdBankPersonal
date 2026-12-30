package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.convert.SysPositionConvert;
import com.target.ydbank.config.org.dto.SysPositionAddDTO;
import com.target.ydbank.config.org.dto.SysPositionUpdateDTO;
import com.target.ydbank.config.org.entity.SysDept;
import com.target.ydbank.config.org.entity.SysPosition;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysDeptMapper;
import com.target.ydbank.config.org.mapper.SysOrgMapper;
import com.target.ydbank.config.org.mapper.SysPositionMapper;
import com.target.ydbank.config.org.mapper.SysRoleMapper;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 岗位管理单元测试，覆盖 R-003（同部门下岗位名称唯一，不同部门可同名）与
 * R-004（被用户引用不可删除，仅可停用）。
 */
@ExtendWith(MockitoExtension.class)
class SysPositionServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-position-001";

    private static final Long ORG_ID = 2001L;

    private static final Long DEPT_A = 2101L;

    private static final Long DEPT_B = 2102L;

    private static final Long ROLE_ID = 2202L;

    private static final Long POSITION_ID = 2301L;

    @Mock
    private SysPositionMapper sysPositionMapper;

    @Mock
    private SysDeptMapper sysDeptMapper;

    @Mock
    private SysOrgMapper sysOrgMapper;

    @Mock
    private SysRoleMapper sysRoleMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final SysPositionConvert sysPositionConvert = Mappers.getMapper(SysPositionConvert.class);

    private SysPositionServiceImpl sysPositionService;

    @BeforeEach
    void setUp() {
        sysPositionService = new SysPositionServiceImpl(sysPositionMapper, sysDeptMapper, sysOrgMapper,
                sysRoleMapper, sysPositionConvert, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    // ==================== R-003「部门 + 岗位名称」联合唯一 ====================

    @Test
    @DisplayName("R-003 新增：不同部门允许同名岗位，唯一性按目标部门判定")
    void addShouldAllowSamePositionNameInDifferentDept() {
        when(sysDeptMapper.selectById(DEPT_B)).thenReturn(dept(DEPT_B, "运维部"));
        when(sysRoleMapper.countById(ROLE_ID)).thenReturn(1L);
        when(sysPositionMapper.countByCode("POS_IT", 0L)).thenReturn(0L);
        when(sysPositionMapper.countByDeptAndName(DEPT_B, "系统管理员岗", 0L)).thenReturn(0L);

        Long positionId = sysPositionService.add(positionAddDTO("POS_IT", "系统管理员岗", DEPT_B), IDEMPOTENT_KEY);

        verify(sysPositionMapper).countByDeptAndName(DEPT_B, "系统管理员岗", 0L);
        ArgumentCaptor<SysPosition> captor = ArgumentCaptor.forClass(SysPosition.class);
        verify(sysPositionMapper).insert(captor.capture());
        SysPosition saved = captor.getValue();
        assertNotNull(positionId);
        assertEquals(DEPT_B, saved.getDeptId());
        assertEquals("系统管理员岗", saved.getPositionName());
        assertEquals(OrgStatus.ENABLED.name(), saved.getStatus());
    }

    @Test
    @DisplayName("R-003 新增：同一部门下同名岗位拒绝新增")
    void addShouldRejectSamePositionNameInSameDept() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "信息科技部"));
        when(sysRoleMapper.countById(ROLE_ID)).thenReturn(1L);
        when(sysPositionMapper.countByCode("POS_IT2", 0L)).thenReturn(0L);
        when(sysPositionMapper.countByDeptAndName(DEPT_A, "系统管理员岗", 0L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysPositionService.add(positionAddDTO("POS_IT2", "系统管理员岗", DEPT_A), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.POSITION_NAME_DUPLICATED.getCode(), exception.getCode());
        verify(sysPositionMapper, never()).insert(any(SysPosition.class));
    }

    @Test
    @DisplayName("R-003 修改：同部门内改名撞名拒绝修改")
    void updateShouldRejectRenameConflictInSameDept() {
        when(sysPositionMapper.selectById(POSITION_ID)).thenReturn(position("POS_SUPER_ADMIN", "超级管理员岗", DEPT_A));
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "信息科技部"));
        when(sysRoleMapper.countById(ROLE_ID)).thenReturn(1L);
        when(sysPositionMapper.countByCode("POS_SUPER_ADMIN", POSITION_ID)).thenReturn(0L);
        when(sysPositionMapper.countByDeptAndName(DEPT_A, "系统管理员岗", POSITION_ID)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysPositionService.update(POSITION_ID,
                        positionUpdateDTO("POS_SUPER_ADMIN", "系统管理员岗", DEPT_A), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.POSITION_NAME_DUPLICATED.getCode(), exception.getCode());
        verify(sysPositionMapper, never()).updateById(any(SysPosition.class));
    }

    @Test
    @DisplayName("新增：岗位编码全局唯一")
    void addShouldRejectDuplicatedPositionCode() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "信息科技部"));
        when(sysRoleMapper.countById(ROLE_ID)).thenReturn(1L);
        when(sysPositionMapper.countByCode("POS_SUPER_ADMIN", 0L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysPositionService.add(positionAddDTO("POS_SUPER_ADMIN", "超级管理员岗", DEPT_A),
                        IDEMPOTENT_KEY));

        assertEquals(ErrorCode.POSITION_CODE_DUPLICATED.getCode(), exception.getCode());
        verify(sysPositionMapper, never()).insert(any(SysPosition.class));
    }

    @Test
    @DisplayName("新增：岗位必须绑定已存在的岗位角色")
    void addShouldRejectUnknownRole() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "信息科技部"));
        when(sysRoleMapper.countById(ROLE_ID)).thenReturn(0L);

        BizException exception = assertThrows(BizException.class,
                () -> sysPositionService.add(positionAddDTO("POS_IT", "信息科技岗", DEPT_A), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ROLE_NOT_FOUND.getCode(), exception.getCode());
        verify(sysPositionMapper, never()).insert(any(SysPosition.class));
    }

    @Test
    @DisplayName("新增：所属机构由所属部门带出，忽略传入值")
    void addShouldDeriveOrgFromDept() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "信息科技部"));
        when(sysRoleMapper.countById(ROLE_ID)).thenReturn(1L);
        when(sysPositionMapper.countByCode("POS_IT", 0L)).thenReturn(0L);
        when(sysPositionMapper.countByDeptAndName(DEPT_A, "信息科技岗", 0L)).thenReturn(0L);
        SysPositionAddDTO dto = positionAddDTO("POS_IT", "信息科技岗", DEPT_A);
        dto.setOrgId(9999L);

        sysPositionService.add(dto, IDEMPOTENT_KEY);

        ArgumentCaptor<SysPosition> captor = ArgumentCaptor.forClass(SysPosition.class);
        verify(sysPositionMapper).insert(captor.capture());
        assertEquals(ORG_ID, captor.getValue().getOrgId());
    }

    // ==================== R-004 被引用不可删除、仅可停用 ====================

    @Test
    @DisplayName("R-004 删除：被用户引用时拒绝删除")
    void deleteShouldRejectWhenUserReferenced() {
        when(sysPositionMapper.selectById(POSITION_ID)).thenReturn(
                position("POS_SUPER_ADMIN", "超级管理员岗", DEPT_A));
        when(sysPositionMapper.countUsers(POSITION_ID)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysPositionService.delete(POSITION_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.POSITION_REFERENCED.getCode(), exception.getCode());
        verify(sysPositionMapper, never()).logicDeleteById(POSITION_ID, null);
    }

    @Test
    @DisplayName("R-004 删除：无引用时执行逻辑删除")
    void deleteShouldLogicDeleteWhenNotReferenced() {
        when(sysPositionMapper.selectById(POSITION_ID)).thenReturn(
                position("POS_SUPER_ADMIN", "超级管理员岗", DEPT_A));
        when(sysPositionMapper.countUsers(POSITION_ID)).thenReturn(0L);
        when(sysPositionMapper.logicDeleteById(POSITION_ID, null)).thenReturn(1);

        sysPositionService.delete(POSITION_ID, IDEMPOTENT_KEY);

        verify(sysPositionMapper).logicDeleteById(POSITION_ID, null);
    }

    @Test
    @DisplayName("R-004 停用：条件更新旧状态为启用")
    void disableShouldUseCasUpdate() {
        when(sysPositionMapper.selectById(POSITION_ID)).thenReturn(
                position("POS_SUPER_ADMIN", "超级管理员岗", DEPT_A));
        when(sysPositionMapper.casUpdateStatus(POSITION_ID, OrgStatus.ENABLED.name(),
                OrgStatus.DISABLED.name(), null)).thenReturn(1);

        sysPositionService.disable(POSITION_ID, IDEMPOTENT_KEY);

        verify(sysPositionMapper).casUpdateStatus(POSITION_ID, OrgStatus.ENABLED.name(),
                OrgStatus.DISABLED.name(), null);
    }

    @Test
    @DisplayName("R-004 停用：条件更新未命中即并发冲突")
    void disableShouldFailOnConcurrentConflict() {
        when(sysPositionMapper.selectById(POSITION_ID)).thenReturn(
                position("POS_SUPER_ADMIN", "超级管理员岗", DEPT_A));
        when(sysPositionMapper.casUpdateStatus(POSITION_ID, OrgStatus.ENABLED.name(),
                OrgStatus.DISABLED.name(), null)).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> sysPositionService.disable(POSITION_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
    }

    private SysDept dept(Long deptId, String deptName) {
        SysDept dept = new SysDept();
        dept.setId(deptId);
        dept.setDeptCode("DEPT_" + deptId);
        dept.setDeptName(deptName);
        dept.setOrgId(ORG_ID);
        dept.setSortNo(10);
        dept.setStatus(OrgStatus.ENABLED.name());
        dept.setVersion(0);
        dept.setDelFlag(0);
        return dept;
    }

    private SysPosition position(String positionCode, String positionName, Long deptId) {
        SysPosition position = new SysPosition();
        position.setId(POSITION_ID);
        position.setPositionCode(positionCode);
        position.setPositionName(positionName);
        position.setOrgId(ORG_ID);
        position.setDeptId(deptId);
        position.setRoleId(ROLE_ID);
        position.setSortNo(10);
        position.setStatus(OrgStatus.ENABLED.name());
        position.setVersion(0);
        position.setDelFlag(0);
        return position;
    }

    private SysPositionAddDTO positionAddDTO(String positionCode, String positionName, Long deptId) {
        SysPositionAddDTO dto = new SysPositionAddDTO();
        dto.setPositionCode(positionCode);
        dto.setPositionName(positionName);
        dto.setDeptId(deptId);
        dto.setRoleId(ROLE_ID);
        dto.setSortNo(10);
        return dto;
    }

    private SysPositionUpdateDTO positionUpdateDTO(String positionCode, String positionName, Long deptId) {
        SysPositionUpdateDTO dto = new SysPositionUpdateDTO();
        dto.setPositionCode(positionCode);
        dto.setPositionName(positionName);
        dto.setDeptId(deptId);
        dto.setRoleId(ROLE_ID);
        dto.setSortNo(20);
        dto.setVersion(1);
        return dto;
    }
}
