package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.convert.FieldDefConvert;
import com.target.ydbank.product.dto.FieldDefAddDTO;
import com.target.ydbank.product.dto.FieldDefSnapshotVO;
import com.target.ydbank.product.dto.FieldDefUpdateDTO;
import com.target.ydbank.product.dto.FieldDefVersionVO;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.mapper.PrdFieldDefMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 字段定义管理单元测试，核心覆盖 R-024（产品创建时快照字段定义版本、字段定义变更不影响已创建产品）
 * 与版本只读、版本游标并发冲突。
 */
@ExtendWith(MockitoExtension.class)
class FieldDefServiceImplTest {

    private static final Long TYPE_ID = 7101L;

    private static final String IDEMPOTENT_KEY = "idem-key-001";

    @Mock
    private PrdFieldDefMapper prdFieldDefMapper;

    @Mock
    private PrdTypeMapper prdTypeMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final FieldDefConvert fieldDefConvert = Mappers.getMapper(FieldDefConvert.class);

    private FieldDefServiceImpl fieldDefService;

    @BeforeEach
    void setUp() {
        fieldDefService = new FieldDefServiceImpl(prdFieldDefMapper, prdTypeMapper, fieldDefConvert, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    // ==================== R-024 版本生成与快照 ====================

    @Test
    @DisplayName("R-024 新增字段：复制当前版本全部字段并生成新版本，版本游标条件递增")
    void addShouldPublishNewVersionWithCopiedFields() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(TYPE_ID, "CURRENT_DEPOSIT", 1));
        when(prdFieldDefMapper.countByFieldCode(TYPE_ID, 1, "incrementAmount")).thenReturn(0L);
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1))
                .thenReturn(List.of(fieldDef(9101L, 1, "prodName", "产品名称")));
        when(prdTypeMapper.casUpdateFieldVersion(TYPE_ID, 1, 2, null)).thenReturn(1);

        Long newFieldId = fieldDefService.add(addDTO("incrementAmount", "最小递增金额", "AMOUNT", "DECLARE", null),
                IDEMPOTENT_KEY);

        ArgumentCaptor<PrdFieldDef> captor = ArgumentCaptor.forClass(PrdFieldDef.class);
        verify(prdFieldDefMapper, times(2)).insert(captor.capture());
        List<PrdFieldDef> inserted = captor.getAllValues();
        assertEquals(2, inserted.size());
        // 旧字段整体复制到新版本，主键重新生成
        PrdFieldDef copied = inserted.stream()
                .filter(def -> "prodName".equals(def.getFieldCode()))
                .findFirst()
                .orElseThrow();
        assertEquals(2, copied.getDefVersion().intValue());
        assertNotEquals(9101L, copied.getId().longValue());
        // 新增字段进入新版本
        PrdFieldDef added = inserted.stream()
                .filter(def -> "incrementAmount".equals(def.getFieldCode()))
                .findFirst()
                .orElseThrow();
        assertEquals(newFieldId, added.getId());
        assertEquals(2, added.getDefVersion().intValue());
        assertEquals("ENABLED", added.getStatus());
        verify(prdTypeMapper).casUpdateFieldVersion(TYPE_ID, 1, 2, null);
    }

    @Test
    @DisplayName("R-024 修改字段：生成新版本，旧版本记录不被更新")
    void updateShouldCreateNewVersionAndKeepOldVersionUntouched() {
        PrdFieldDef prodName = fieldDef(9101L, 1, "prodName", "产品名称");
        PrdFieldDef execRate = fieldDef(9102L, 1, "execRate", "执行利率");
        execRate.setDataType("RATE");
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(TYPE_ID, "CURRENT_DEPOSIT", 1));
        when(prdFieldDefMapper.selectById(9101L)).thenReturn(prodName);
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(List.of(prodName, execRate));
        when(prdTypeMapper.casUpdateFieldVersion(TYPE_ID, 1, 2, null)).thenReturn(1);

        fieldDefService.update(9101L, updateDTO("产品名称（新）"), IDEMPOTENT_KEY);

        verify(prdFieldDefMapper, never()).updateById(any(PrdFieldDef.class));
        ArgumentCaptor<PrdFieldDef> captor = ArgumentCaptor.forClass(PrdFieldDef.class);
        verify(prdFieldDefMapper, times(2)).insert(captor.capture());
        List<PrdFieldDef> inserted = captor.getAllValues();
        PrdFieldDef updated = inserted.stream()
                .filter(def -> "prodName".equals(def.getFieldCode()))
                .findFirst()
                .orElseThrow();
        assertEquals("产品名称（新）", updated.getFieldName());
        assertEquals(2, updated.getDefVersion().intValue());
        assertNotEquals(9101L, updated.getId().longValue());
        PrdFieldDef untouched = inserted.stream()
                .filter(def -> "execRate".equals(def.getFieldCode()))
                .findFirst()
                .orElseThrow();
        assertEquals("执行利率", untouched.getFieldName());
        assertEquals(2, untouched.getDefVersion().intValue());
    }

    @Test
    @DisplayName("R-024 快照：产品创建固化版本号与字段清单，后续版本变更不影响已快照内容")
    void snapshotShouldRemainStableAfterNewVersionPublished() {
        PrdFieldDef v1Field = fieldDef(9101L, 1, "prodName", "产品名称");
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(TYPE_ID, "CURRENT_DEPOSIT", 1));
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(List.of(v1Field));

        // 产品创建：快照版本 1
        FieldDefSnapshotVO snapshot = fieldDefService.snapshot(TYPE_ID);
        assertEquals(1, snapshot.getFieldVersion().intValue());
        assertEquals("CURRENT_DEPOSIT", snapshot.getProdTypeCode());
        assertEquals(1, snapshot.getFields().size());

        // 字段定义变更：生成版本 2
        when(prdFieldDefMapper.countByFieldCode(TYPE_ID, 1, "execRate")).thenReturn(0L);
        when(prdTypeMapper.casUpdateFieldVersion(TYPE_ID, 1, 2, null)).thenReturn(1);
        fieldDefService.add(addDTO("execRate", "执行利率", "RATE", "DECLARE", null), IDEMPOTENT_KEY);

        // 版本 1 的内容未被改写：已创建产品按其固化版本读取到的字段清单不变
        assertEquals(1, snapshot.getFieldVersion().intValue());
        assertEquals(1, snapshot.getFields().size());
        assertEquals("prodName", snapshot.getFields().get(0).getFieldCode());
        verify(prdFieldDefMapper, never()).updateById(any(PrdFieldDef.class));
    }

    @Test
    @DisplayName("R-024 版本：字段清单标记当前版本，最新版本在前")
    void versionsShouldMarkCurrentVersion() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(TYPE_ID, "CURRENT_DEPOSIT", 2));
        FieldDefVersionVO current = versionStat(2, 3L);
        FieldDefVersionVO history = versionStat(1, 2L);
        when(prdFieldDefMapper.selectVersionStats(TYPE_ID)).thenReturn(List.of(current, history));

        List<FieldDefVersionVO> versions = fieldDefService.versions(TYPE_ID);

        assertTrue(versions.get(0).getCurrent());
        assertFalse(versions.get(1).getCurrent());
        assertEquals(3L, versions.get(0).getFieldCount().longValue());
    }

    @Test
    @DisplayName("快照：产品类型不存在即拒绝")
    void snapshotShouldRejectMissingProdType() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(null);

        BizException exception = assertThrows(BizException.class, () -> fieldDefService.snapshot(TYPE_ID));

        assertEquals(ErrorCode.PRODUCT_TYPE_NOT_FOUND.getCode(), exception.getCode());
    }

    // ==================== 版本只读与并发 ====================

    @Test
    @DisplayName("版本只读：历史版本字段不可修改，仅当前版本可改")
    void updateShouldRejectHistoricalVersion() {
        PrdFieldDef historical = fieldDef(9101L, 1, "prodName", "产品名称");
        when(prdFieldDefMapper.selectById(9101L)).thenReturn(historical);
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(TYPE_ID, "CURRENT_DEPOSIT", 2));

        BizException exception = assertThrows(BizException.class,
                () -> fieldDefService.update(9101L, updateDTO("产品名称（新）"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.FIELD_DEF_VERSION_IMMUTABLE.getCode(), exception.getCode());
        verify(prdFieldDefMapper, never()).insert(any(PrdFieldDef.class));
    }

    @Test
    @DisplayName("并发：版本游标已被其他请求推进时发布新版本失败")
    void publishShouldFailWhenVersionCursorChanged() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(TYPE_ID, "CURRENT_DEPOSIT", 1));
        when(prdFieldDefMapper.countByFieldCode(TYPE_ID, 1, "execRate")).thenReturn(0L);
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1))
                .thenReturn(List.of(fieldDef(9101L, 1, "prodName", "产品名称")));
        when(prdTypeMapper.casUpdateFieldVersion(TYPE_ID, 1, 2, null)).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> fieldDefService.add(addDTO("execRate", "执行利率", "RATE", "DECLARE", null), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
        // 业务失败释放幂等键，允许重试
        verify(redisTemplate).delete(anyString());
    }

    @Test
    @DisplayName("新增：同一版本内字段编码重复即拒绝")
    void addShouldRejectDuplicatedFieldCode() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(TYPE_ID, "CURRENT_DEPOSIT", 1));
        when(prdFieldDefMapper.countByFieldCode(TYPE_ID, 1, "prodName")).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> fieldDefService.add(addDTO("prodName", "产品名称", "STRING", "DECLARE", null), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.FIELD_DEF_CODE_DUPLICATED.getCode(), exception.getCode());
        verify(prdFieldDefMapper, never()).insert(any(PrdFieldDef.class));
    }

    @Test
    @DisplayName("新增：字典类型未指定字典来源即拒绝")
    void addShouldRejectDictTypeWithoutDictSource() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(TYPE_ID, "CURRENT_DEPOSIT", 1));

        BizException exception = assertThrows(BizException.class,
                () -> fieldDefService.add(addDTO("riskLevel", "风险等级", "DICT", "DECLARE", null), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
        verify(prdFieldDefMapper, never()).insert(any(PrdFieldDef.class));
    }

    @Test
    @DisplayName("停用字段：生成新版本并保留旧版本启用状态")
    void disableShouldPublishNewVersionWithDisabledStatus() {
        PrdFieldDef prodName = fieldDef(9101L, 1, "prodName", "产品名称");
        when(prdFieldDefMapper.selectById(9101L)).thenReturn(prodName);
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(TYPE_ID, "CURRENT_DEPOSIT", 1));
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(List.of(prodName));
        when(prdTypeMapper.casUpdateFieldVersion(TYPE_ID, 1, 2, null)).thenReturn(1);

        fieldDefService.disable(9101L, IDEMPOTENT_KEY);

        ArgumentCaptor<PrdFieldDef> captor = ArgumentCaptor.forClass(PrdFieldDef.class);
        verify(prdFieldDefMapper).insert(captor.capture());
        PrdFieldDef disabled = captor.getValue();
        assertEquals("DISABLED", disabled.getStatus());
        assertEquals(2, disabled.getDefVersion().intValue());
        assertNotEquals(9101L, disabled.getId().longValue());
        // 旧版本记录仍为启用，已创建产品不受影响
        assertEquals("ENABLED", prodName.getStatus());
        assertEquals(1, prodName.getDefVersion().intValue());
    }

    private PrdType prodType(Long id, String prodTypeCode, int fieldVersion) {
        PrdType type = new PrdType();
        type.setId(id);
        type.setProdTypeCode(prodTypeCode);
        type.setProdTypeName("活期存款");
        type.setCategory("DEPOSIT");
        type.setFieldVersion(fieldVersion);
        type.setSortNo(10);
        type.setStatus("ENABLED");
        type.setVersion(0);
        type.setDelFlag(0);
        return type;
    }

    private PrdFieldDef fieldDef(Long id, int defVersion, String fieldCode, String fieldName) {
        PrdFieldDef def = new PrdFieldDef();
        def.setId(id);
        def.setProdTypeId(TYPE_ID);
        def.setDefVersion(defVersion);
        def.setFieldCode(fieldCode);
        def.setFieldName(fieldName);
        def.setDataType("STRING");
        def.setStage("DECLARE");
        def.setGroupName("基础信息");
        def.setRequiredFlag(1);
        def.setSortNo(10);
        def.setStatus("ENABLED");
        def.setVersion(0);
        def.setDelFlag(0);
        return def;
    }

    private FieldDefAddDTO addDTO(String fieldCode, String fieldName, String dataType, String stage,
                                  String dictTypeCode) {
        FieldDefAddDTO dto = new FieldDefAddDTO();
        dto.setProdTypeId(TYPE_ID);
        dto.setFieldCode(fieldCode);
        dto.setFieldName(fieldName);
        dto.setDataType(dataType);
        dto.setStage(stage);
        dto.setGroupName("基础信息");
        dto.setRequiredFlag(1);
        dto.setDictTypeCode(dictTypeCode);
        dto.setSortNo(20);
        return dto;
    }

    private FieldDefUpdateDTO updateDTO(String fieldName) {
        FieldDefUpdateDTO dto = new FieldDefUpdateDTO();
        dto.setFieldCode("prodName");
        dto.setFieldName(fieldName);
        dto.setDataType("STRING");
        dto.setStage("DECLARE");
        dto.setGroupName("基础信息");
        dto.setRequiredFlag(1);
        dto.setSortNo(10);
        dto.setVersion(0);
        return dto;
    }

    private FieldDefVersionVO versionStat(int defVersion, Long fieldCount) {
        FieldDefVersionVO vo = new FieldDefVersionVO();
        vo.setDefVersion(defVersion);
        vo.setFieldCount(fieldCount);
        return vo;
    }
}
