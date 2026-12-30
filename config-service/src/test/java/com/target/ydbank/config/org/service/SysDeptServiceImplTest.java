package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.convert.SysDeptConvert;
import com.target.ydbank.config.org.dto.SysDeptAddDTO;
import com.target.ydbank.config.org.dto.SysDeptUpdateDTO;
import com.target.ydbank.config.org.entity.SysDept;
import com.target.ydbank.config.org.entity.SysOrg;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.enums.OrgType;
import com.target.ydbank.config.org.mapper.SysDeptMapper;
import com.target.ydbank.config.org.mapper.SysOrgMapper;
import com.target.ydbank.config.org.mapper.SysPositionMapper;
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
 * 部门管理单元测试，覆盖 R-002（同机构下部门名称唯一，不同机构可同名）与
 * R-004（被岗位或用户引用不可删除，仅可停用）。
 */
@ExtendWith(MockitoExtension.class)
class SysDeptServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-dept-001";

    private static final Long ORG_A = 2001L;

    private static final Long ORG_B = 2002L;

    private static final Long DEPT_A = 2101L;

    @Mock
    private SysDeptMapper sysDeptMapper;

    @Mock
    private SysOrgMapper sysOrgMapper;

    @Mock
    private SysPositionMapper sysPositionMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final SysDeptConvert sysDeptConvert = Mappers.getMapper(SysDeptConvert.class);

    private SysDeptServiceImpl sysDeptService;

    @BeforeEach
    void setUp() {
        sysDeptService = new SysDeptServiceImpl(sysDeptMapper, sysOrgMapper, sysPositionMapper,
                sysDeptConvert, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    // ==================== R-002「机构 + 部门名称」联合唯一 ====================

    @Test
    @DisplayName("R-002 新增：不同机构允许同名部门，唯一性按目标机构判定")
    void addShouldAllowSameDeptNameInDifferentOrg() {
        when(sysOrgMapper.selectById(ORG_B)).thenReturn(org(ORG_B, OrgType.INTERNAL));
        when(sysDeptMapper.countByCode("DEPT_IT", 0L)).thenReturn(0L);
        when(sysDeptMapper.countByOrgAndName(ORG_B, "信息科技部", 0L)).thenReturn(0L);

        Long deptId = sysDeptService.add(deptAddDTO("DEPT_IT", "信息科技部", ORG_B), IDEMPOTENT_KEY);

        verify(sysDeptMapper).countByOrgAndName(ORG_B, "信息科技部", 0L);
        ArgumentCaptor<SysDept> captor = ArgumentCaptor.forClass(SysDept.class);
        verify(sysDeptMapper).insert(captor.capture());
        SysDept saved = captor.getValue();
        assertNotNull(deptId);
        assertEquals(ORG_B, saved.getOrgId());
        assertEquals("信息科技部", saved.getDeptName());
        assertEquals(OrgStatus.ENABLED.name(), saved.getStatus());
    }

    @Test
    @DisplayName("R-002 新增：同一机构下同名部门拒绝新增")
    void addShouldRejectSameDeptNameInSameOrg() {
        when(sysOrgMapper.selectById(ORG_A)).thenReturn(org(ORG_A, OrgType.INTERNAL));
        when(sysDeptMapper.countByCode("DEPT_IT2", 0L)).thenReturn(0L);
        when(sysDeptMapper.countByOrgAndName(ORG_A, "信息科技部", 0L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysDeptService.add(deptAddDTO("DEPT_IT2", "信息科技部", ORG_A), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DEPT_NAME_DUPLICATED.getCode(), exception.getCode());
        verify(sysDeptMapper, never()).insert(any(SysDept.class));
    }

    @Test
    @DisplayName("R-002 修改：同机构内改名撞名拒绝修改")
    void updateShouldRejectRenameConflictInSameOrg() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "DEPT_IT", "信息科技部", ORG_A));
        when(sysOrgMapper.selectById(ORG_A)).thenReturn(org(ORG_A, OrgType.INTERNAL));
        when(sysDeptMapper.countByCode("DEPT_IT", DEPT_A)).thenReturn(0L);
        when(sysDeptMapper.countByOrgAndName(ORG_A, "运维部", DEPT_A)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysDeptService.update(DEPT_A, deptUpdateDTO("DEPT_IT", "运维部", ORG_A), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DEPT_NAME_DUPLICATED.getCode(), exception.getCode());
        verify(sysDeptMapper, never()).updateById(any(SysDept.class));
    }

    @Test
    @DisplayName("R-002 新增：仅内部机构可建立部门")
    void addShouldRejectExternalOrg() {
        when(sysOrgMapper.selectById(ORG_B)).thenReturn(org(ORG_B, OrgType.EXTERNAL));

        BizException exception = assertThrows(BizException.class,
                () -> sysDeptService.add(deptAddDTO("DEPT_X", "合作部", ORG_B), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DEPT_ORG_NOT_INTERNAL.getCode(), exception.getCode());
        verify(sysDeptMapper, never()).insert(any(SysDept.class));
    }

    @Test
    @DisplayName("新增：部门编码全局唯一")
    void addShouldRejectDuplicatedDeptCode() {
        when(sysOrgMapper.selectById(ORG_A)).thenReturn(org(ORG_A, OrgType.INTERNAL));
        when(sysDeptMapper.countByCode("DEPT_IT", 0L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysDeptService.add(deptAddDTO("DEPT_IT", "信息科技部", ORG_A), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DEPT_CODE_DUPLICATED.getCode(), exception.getCode());
        verify(sysDeptMapper, never()).insert(any(SysDept.class));
    }

    @Test
    @DisplayName("修改：部门调整所属机构时同步刷新其下岗位的所属机构")
    void updateShouldCascadePositionOrgWhenOrgChanged() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "DEPT_IT", "信息科技部", ORG_A));
        when(sysOrgMapper.selectById(ORG_B)).thenReturn(org(ORG_B, OrgType.INTERNAL));
        when(sysDeptMapper.countByCode("DEPT_IT", DEPT_A)).thenReturn(0L);
        when(sysDeptMapper.countByOrgAndName(ORG_B, "信息科技部", DEPT_A)).thenReturn(0L);
        when(sysDeptMapper.updateById(any(SysDept.class))).thenReturn(1);

        sysDeptService.update(DEPT_A, deptUpdateDTO("DEPT_IT", "信息科技部", ORG_B), IDEMPOTENT_KEY);

        verify(sysPositionMapper).updateOrgIdByDeptId(DEPT_A, ORG_B, null);
    }

    // ==================== R-004 被引用不可删除、仅可停用 ====================

    @Test
    @DisplayName("R-004 删除：被岗位引用时拒绝删除")
    void deleteShouldRejectWhenPositionReferenced() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "DEPT_IT", "信息科技部", ORG_A));
        when(sysDeptMapper.countPositions(DEPT_A)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysDeptService.delete(DEPT_A, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DEPT_REFERENCED.getCode(), exception.getCode());
        verify(sysDeptMapper, never()).logicDeleteById(DEPT_A, null);
    }

    @Test
    @DisplayName("R-004 删除：被用户引用时拒绝删除")
    void deleteShouldRejectWhenUserReferenced() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "DEPT_IT", "信息科技部", ORG_A));
        when(sysDeptMapper.countPositions(DEPT_A)).thenReturn(0L);
        when(sysDeptMapper.countUsers(DEPT_A)).thenReturn(3L);

        BizException exception = assertThrows(BizException.class,
                () -> sysDeptService.delete(DEPT_A, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DEPT_REFERENCED.getCode(), exception.getCode());
        verify(sysDeptMapper, never()).logicDeleteById(DEPT_A, null);
    }

    @Test
    @DisplayName("R-004 删除：无引用时执行逻辑删除")
    void deleteShouldLogicDeleteWhenNotReferenced() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "DEPT_IT", "信息科技部", ORG_A));
        when(sysDeptMapper.countPositions(DEPT_A)).thenReturn(0L);
        when(sysDeptMapper.countUsers(DEPT_A)).thenReturn(0L);
        when(sysDeptMapper.logicDeleteById(DEPT_A, null)).thenReturn(1);

        sysDeptService.delete(DEPT_A, IDEMPOTENT_KEY);

        verify(sysDeptMapper).logicDeleteById(DEPT_A, null);
    }

    @Test
    @DisplayName("R-004 停用：条件更新旧状态为启用")
    void disableShouldUseCasUpdate() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "DEPT_IT", "信息科技部", ORG_A));
        when(sysDeptMapper.casUpdateStatus(DEPT_A, OrgStatus.ENABLED.name(), OrgStatus.DISABLED.name(), null))
                .thenReturn(1);

        sysDeptService.disable(DEPT_A, IDEMPOTENT_KEY);

        verify(sysDeptMapper).casUpdateStatus(DEPT_A, OrgStatus.ENABLED.name(), OrgStatus.DISABLED.name(), null);
    }

    @Test
    @DisplayName("R-004 停用：条件更新未命中即并发冲突")
    void disableShouldFailOnConcurrentConflict() {
        when(sysDeptMapper.selectById(DEPT_A)).thenReturn(dept(DEPT_A, "DEPT_IT", "信息科技部", ORG_A));
        when(sysDeptMapper.casUpdateStatus(DEPT_A, OrgStatus.ENABLED.name(), OrgStatus.DISABLED.name(), null))
                .thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> sysDeptService.disable(DEPT_A, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
    }

    private SysOrg org(Long orgId, OrgType orgType) {
        SysOrg org = new SysOrg();
        org.setId(orgId);
        org.setOrgCode("ORG_" + orgId);
        org.setOrgName("机构" + orgId);
        org.setOrgType(orgType.name());
        org.setOrgPath("/" + orgId);
        org.setOrgLevel(1);
        org.setSortNo(10);
        org.setStatus(OrgStatus.ENABLED.name());
        org.setVersion(0);
        org.setDelFlag(0);
        return org;
    }

    private SysDept dept(Long deptId, String deptCode, String deptName, Long orgId) {
        SysDept dept = new SysDept();
        dept.setId(deptId);
        dept.setDeptCode(deptCode);
        dept.setDeptName(deptName);
        dept.setOrgId(orgId);
        dept.setSortNo(10);
        dept.setStatus(OrgStatus.ENABLED.name());
        dept.setVersion(0);
        dept.setDelFlag(0);
        return dept;
    }

    private SysDeptAddDTO deptAddDTO(String deptCode, String deptName, Long orgId) {
        SysDeptAddDTO dto = new SysDeptAddDTO();
        dto.setDeptCode(deptCode);
        dto.setDeptName(deptName);
        dto.setOrgId(orgId);
        dto.setSortNo(10);
        return dto;
    }

    private SysDeptUpdateDTO deptUpdateDTO(String deptCode, String deptName, Long orgId) {
        SysDeptUpdateDTO dto = new SysDeptUpdateDTO();
        dto.setDeptCode(deptCode);
        dto.setDeptName(deptName);
        dto.setOrgId(orgId);
        dto.setSortNo(20);
        dto.setVersion(1);
        return dto;
    }
}
