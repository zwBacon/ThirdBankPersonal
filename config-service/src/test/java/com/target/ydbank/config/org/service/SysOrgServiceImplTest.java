package com.target.ydbank.config.org.service;

import com.target.ydbank.config.org.convert.SysOrgConvert;
import com.target.ydbank.config.org.dto.SysOrgAddDTO;
import com.target.ydbank.config.org.dto.SysOrgUpdateDTO;
import com.target.ydbank.config.org.entity.SysOrg;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.enums.OrgType;
import com.target.ydbank.config.org.mapper.OrgReferenceMapper;
import com.target.ydbank.config.org.mapper.SysOrgMapper;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 机构管理单元测试，覆盖 R-001（机构代码全局唯一、创建后不可修改、停用后不可复用）
 * 与 R-004（被引用不可删除仅可停用、停用前下级须先停用）。
 */
@ExtendWith(MockitoExtension.class)
class SysOrgServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-key-001";

    @Mock
    private SysOrgMapper sysOrgMapper;

    @Mock
    private OrgReferenceMapper orgReferenceMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final SysOrgConvert sysOrgConvert = Mappers.getMapper(SysOrgConvert.class);

    private SysOrgServiceImpl sysOrgService;

    @BeforeEach
    void setUp() {
        sysOrgService = new SysOrgServiceImpl(sysOrgMapper, orgReferenceMapper, sysOrgConvert, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    // ==================== R-001 机构代码全局唯一、创建后不可修改、停用后不可复用 ====================

    @Test
    @DisplayName("R-001 新增：机构代码重复直接拒绝，停用机构仍占用代码不可复用")
    void addShouldRejectDuplicatedOrgCode() {
        when(sysOrgMapper.countByOrgCode("ORG_IT")).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysOrgService.add(internalAddDTO("ORG_IT", null), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ORG_CODE_DUPLICATED.getCode(), exception.getCode());
        verify(sysOrgMapper, never()).insert(any(SysOrg.class));
        // 业务失败释放幂等键，允许修正后重试
        verify(redisTemplate).delete(anyString());
    }

    @Test
    @DisplayName("R-001 新增：内部机构自动计算层级与层级路径")
    void addInternalOrgShouldFillLevelAndPath() {
        when(sysOrgMapper.countByOrgCode("ORG_IT")).thenReturn(0L);
        when(sysOrgMapper.selectById(2001L)).thenReturn(internalOrg(2001L, "YDBANK", null, "/2001", 1));

        Long orgId = sysOrgService.add(internalAddDTO("ORG_IT", 2001L), IDEMPOTENT_KEY);

        ArgumentCaptor<SysOrg> captor = ArgumentCaptor.forClass(SysOrg.class);
        verify(sysOrgMapper).insert(captor.capture());
        SysOrg saved = captor.getValue();
        assertNotNull(orgId);
        assertEquals(orgId, saved.getId());
        assertEquals("ORG_IT", saved.getOrgCode());
        assertEquals(OrgType.INTERNAL.name(), saved.getOrgType());
        assertEquals(Long.valueOf(2001L), saved.getParentId());
        assertEquals(2, saved.getOrgLevel().intValue());
        assertEquals("/2001/" + orgId, saved.getOrgPath());
        assertEquals(OrgStatus.ENABLED.name(), saved.getStatus());
    }

    @Test
    @DisplayName("R-001 新增：外部机构平铺，指定上级机构即拒绝")
    void addExternalOrgShouldRejectParent() {
        when(sysOrgMapper.countByOrgCode("EXT_BANK")).thenReturn(0L);

        BizException exception = assertThrows(BizException.class,
                () -> sysOrgService.add(externalAddDTO("EXT_BANK", 2001L), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ORG_PARENT_INVALID.getCode(), exception.getCode());
        verify(sysOrgMapper, never()).insert(any(SysOrg.class));
    }

    @Test
    @DisplayName("R-001 新增：外部机构无上级，层级固定为 1")
    void addExternalOrgShouldBeFlat() {
        when(sysOrgMapper.countByOrgCode("EXT_BANK")).thenReturn(0L);

        Long orgId = sysOrgService.add(externalAddDTO("EXT_BANK", null), IDEMPOTENT_KEY);

        ArgumentCaptor<SysOrg> captor = ArgumentCaptor.forClass(SysOrg.class);
        verify(sysOrgMapper).insert(captor.capture());
        SysOrg saved = captor.getValue();
        assertNull(saved.getParentId());
        assertEquals(1, saved.getOrgLevel().intValue());
        assertEquals("/" + orgId, saved.getOrgPath());
    }

    @Test
    @DisplayName("R-001 修改：请求携带的机构代码被忽略，库中代码不变")
    void updateShouldIgnoreOrgCode() {
        SysOrg existing = internalOrg(2002L, "ORG_OLD", 2001L, "/2001/2002", 2);
        when(sysOrgMapper.selectById(2002L)).thenReturn(existing);
        when(sysOrgMapper.selectById(2001L)).thenReturn(internalOrg(2001L, "YDBANK", null, "/2001", 1));
        when(sysOrgMapper.updateById(any(SysOrg.class))).thenReturn(1);

        SysOrgUpdateDTO dto = new SysOrgUpdateDTO();
        dto.setOrgCode("ORG_NEW");
        dto.setOrgName("机构改名");
        dto.setOrgType(OrgType.INTERNAL.name());
        dto.setParentId(2001L);
        dto.setSortNo(20);
        dto.setVersion(3);
        sysOrgService.update(2002L, dto, IDEMPOTENT_KEY);

        ArgumentCaptor<SysOrg> captor = ArgumentCaptor.forClass(SysOrg.class);
        verify(sysOrgMapper).updateById(captor.capture());
        SysOrg updated = captor.getValue();
        assertEquals("ORG_OLD", updated.getOrgCode());
        assertEquals("机构改名", updated.getOrgName());
        assertEquals("/2001/2002", updated.getOrgPath());
        assertEquals(2, updated.getOrgLevel().intValue());
        verify(sysOrgMapper, never()).updateDescendantPath(anyString(), anyInt(), anyInt(), anyString(), any());
    }

    @Test
    @DisplayName("R-001 修改：机构类型创建后不可修改")
    void updateShouldRejectOrgTypeChange() {
        when(sysOrgMapper.selectById(2002L)).thenReturn(
                internalOrg(2002L, "ORG_OLD", 2001L, "/2001/2002", 2));

        SysOrgUpdateDTO dto = new SysOrgUpdateDTO();
        dto.setOrgName("机构改名");
        dto.setOrgType(OrgType.EXTERNAL.name());
        dto.setVersion(3);

        BizException exception = assertThrows(BizException.class,
                () -> sysOrgService.update(2002L, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
        verify(sysOrgMapper, never()).updateById(any(SysOrg.class));
    }

    // ==================== R-004 被引用不可删除、停用须先停用下级 ====================

    @Test
    @DisplayName("R-004 删除：被部门引用时拒绝删除，仅可停用")
    void deleteShouldRejectWhenDeptReferenced() {
        when(sysOrgMapper.selectById(2002L)).thenReturn(
                internalOrg(2002L, "ORG_IT", 2001L, "/2001/2002", 2));
        when(orgReferenceMapper.countDepts(2002L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysOrgService.delete(2002L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ORG_REFERENCED.getCode(), exception.getCode());
        verify(sysOrgMapper, never()).logicDeleteById(2002L, null);
    }

    @Test
    @DisplayName("R-004 删除：被用户引用时拒绝删除，仅可停用")
    void deleteShouldRejectWhenUserReferenced() {
        when(sysOrgMapper.selectById(2002L)).thenReturn(
                internalOrg(2002L, "ORG_IT", 2001L, "/2001/2002", 2));
        when(orgReferenceMapper.countUsers(2002L)).thenReturn(2L);

        BizException exception = assertThrows(BizException.class,
                () -> sysOrgService.delete(2002L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ORG_REFERENCED.getCode(), exception.getCode());
        verify(sysOrgMapper, never()).logicDeleteById(2002L, null);
    }

    @Test
    @DisplayName("R-004 删除：存在下级机构时拒绝删除")
    void deleteShouldRejectWhenChildOrgExists() {
        when(sysOrgMapper.selectById(2002L)).thenReturn(
                internalOrg(2002L, "ORG_IT", 2001L, "/2001/2002", 2));
        when(sysOrgMapper.countChildren(2002L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysOrgService.delete(2002L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ORG_REFERENCED.getCode(), exception.getCode());
        verify(sysOrgMapper, never()).deleteById(2002L);
    }

    @Test
    @DisplayName("R-004 删除：无引用时执行逻辑删除")
    void deleteShouldLogicDeleteWhenNotReferenced() {
        when(sysOrgMapper.selectById(2002L)).thenReturn(
                internalOrg(2002L, "ORG_IT", 2001L, "/2001/2002", 2));
        when(sysOrgMapper.logicDeleteById(2002L, null)).thenReturn(1);

        sysOrgService.delete(2002L, IDEMPOTENT_KEY);

        verify(sysOrgMapper).logicDeleteById(2002L, null);
    }

    @Test
    @DisplayName("R-004 停用：其下部门未全部停用时拒绝停用")
    void disableShouldRejectWhenEnabledDeptExists() {
        when(sysOrgMapper.selectById(2002L)).thenReturn(
                internalOrg(2002L, "ORG_IT", 2001L, "/2001/2002", 2));
        when(orgReferenceMapper.countEnabledDepts(2002L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysOrgService.disable(2002L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ORG_SUB_NOT_DISABLED.getCode(), exception.getCode());
        verify(sysOrgMapper, never()).casUpdateStatus(any(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("R-004 停用：其下岗位未全部停用时拒绝停用")
    void disableShouldRejectWhenEnabledPositionExists() {
        when(sysOrgMapper.selectById(2002L)).thenReturn(
                internalOrg(2002L, "ORG_IT", 2001L, "/2001/2002", 2));
        when(orgReferenceMapper.countEnabledDepts(2002L)).thenReturn(0L);
        when(orgReferenceMapper.countEnabledPositions(2002L)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> sysOrgService.disable(2002L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ORG_SUB_NOT_DISABLED.getCode(), exception.getCode());
        verify(sysOrgMapper, never()).casUpdateStatus(any(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("R-004 停用：条件更新旧状态为启用，命中即停用")
    void disableShouldUseCasUpdate() {
        when(sysOrgMapper.selectById(2002L)).thenReturn(
                internalOrg(2002L, "ORG_IT", 2001L, "/2001/2002", 2));
        when(orgReferenceMapper.countEnabledDepts(2002L)).thenReturn(0L);
        when(orgReferenceMapper.countEnabledPositions(2002L)).thenReturn(0L);
        when(sysOrgMapper.casUpdateStatus(2002L, OrgStatus.ENABLED.name(), OrgStatus.DISABLED.name(), null))
                .thenReturn(1);

        sysOrgService.disable(2002L, IDEMPOTENT_KEY);

        verify(sysOrgMapper).casUpdateStatus(2002L, OrgStatus.ENABLED.name(), OrgStatus.DISABLED.name(), null);
    }

    @Test
    @DisplayName("R-004 停用：条件更新未命中即并发冲突")
    void disableShouldFailOnConcurrentConflict() {
        when(sysOrgMapper.selectById(2002L)).thenReturn(
                internalOrg(2002L, "ORG_IT", 2001L, "/2001/2002", 2));
        when(orgReferenceMapper.countEnabledDepts(2002L)).thenReturn(0L);
        when(orgReferenceMapper.countEnabledPositions(2002L)).thenReturn(0L);
        when(sysOrgMapper.casUpdateStatus(2002L, OrgStatus.ENABLED.name(), OrgStatus.DISABLED.name(), null))
                .thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> sysOrgService.disable(2002L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("启用：条件更新旧状态为停用")
    void enableShouldUseCasUpdate() {
        SysOrg disabled = internalOrg(2002L, "ORG_IT", 2001L, "/2001/2002", 2);
        disabled.setStatus(OrgStatus.DISABLED.name());
        when(sysOrgMapper.selectById(2002L)).thenReturn(disabled);
        when(sysOrgMapper.casUpdateStatus(2002L, OrgStatus.DISABLED.name(), OrgStatus.ENABLED.name(), null))
                .thenReturn(1);

        sysOrgService.enable(2002L, IDEMPOTENT_KEY);

        verify(sysOrgMapper).casUpdateStatus(2002L, OrgStatus.DISABLED.name(), OrgStatus.ENABLED.name(), null);
    }

    private SysOrgAddDTO internalAddDTO(String orgCode, Long parentId) {
        SysOrgAddDTO dto = new SysOrgAddDTO();
        dto.setOrgCode(orgCode);
        dto.setOrgName("信息科技部机构");
        dto.setOrgType(OrgType.INTERNAL.name());
        dto.setParentId(parentId);
        dto.setSortNo(10);
        return dto;
    }

    private SysOrgAddDTO externalAddDTO(String orgCode, Long parentId) {
        SysOrgAddDTO dto = new SysOrgAddDTO();
        dto.setOrgCode(orgCode);
        dto.setOrgName("合作银行");
        dto.setOrgType(OrgType.EXTERNAL.name());
        dto.setParentId(parentId);
        dto.setContactName("张三");
        dto.setContactPhone("13800000000");
        return dto;
    }

    private SysOrg internalOrg(Long id, String orgCode, Long parentId, String orgPath, int orgLevel) {
        SysOrg org = new SysOrg();
        org.setId(id);
        org.setOrgCode(orgCode);
        org.setOrgName("机构" + id);
        org.setOrgType(OrgType.INTERNAL.name());
        org.setParentId(parentId);
        org.setOrgPath(orgPath);
        org.setOrgLevel(orgLevel);
        org.setSortNo(10);
        org.setStatus(OrgStatus.ENABLED.name());
        org.setVersion(0);
        org.setDelFlag(0);
        return org;
    }
}
