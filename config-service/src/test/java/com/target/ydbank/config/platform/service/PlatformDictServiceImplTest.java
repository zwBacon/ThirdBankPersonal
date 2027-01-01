package com.target.ydbank.config.platform.service;

import com.target.ydbank.config.platform.dto.DictItemAddDTO;
import com.target.ydbank.config.platform.dto.DictItemUpdateDTO;
import com.target.ydbank.config.platform.dto.DictItemVO;
import com.target.ydbank.config.platform.dto.DictTypeQueryDTO;
import com.target.ydbank.config.platform.dto.DictTypeUpdateDTO;
import com.target.ydbank.config.platform.dto.DictTypeVO;
import com.target.ydbank.config.platform.entity.PltDictItem;
import com.target.ydbank.config.platform.entity.PltDictType;
import com.target.ydbank.config.platform.mapper.PltDictItemMapper;
import com.target.ydbank.config.platform.mapper.PltDictTypeMapper;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.DataScopeInterceptor;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.ModuleContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * 字典管理单元测试，覆盖 R-020（字典值不可改、字典项只可停用、全局字典只读）、
 * R-021（模块字典仅本模块可见可改，超管跨模块查看走显式旁路）。
 */
@ExtendWith(MockitoExtension.class)
class PlatformDictServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-dict-001";

    private static final String MODULE_PRODUCT = "PRODUCT";

    private static final String MODULE_CONFIG = "CONFIG";

    private static final Long TYPE_ID = 5001L;

    private static final Long ITEM_ID = 5101L;

    @Mock
    private PltDictTypeMapper dictTypeMapper;

    @Mock
    private PltDictItemMapper dictItemMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private PlatformDictServiceImpl dictService;

    @BeforeEach
    void setUp() {
        dictService = new PlatformDictServiceImpl(dictTypeMapper, dictItemMapper, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        ModuleContext.set(MODULE_PRODUCT);
    }

    @AfterEach
    void tearDown() {
        ModuleContext.clear();
        UserContextHolder.clear();
        DataScopeInterceptor.clearBypass();
    }

    // ==================== R-020 ====================

    @Test
    @DisplayName("R-020 修改字典项：字典值不被修改，只更新显示名与排序")
    void updateItemShouldKeepItemValue() {
        when(dictItemMapper.selectById(ITEM_ID)).thenReturn(item(ITEM_ID, MODULE_PRODUCT, "A"));
        when(dictTypeMapper.selectById(TYPE_ID)).thenReturn(type(TYPE_ID, MODULE_PRODUCT, 0));
        when(dictItemMapper.updateById(any(PltDictItem.class))).thenReturn(1);

        DictItemUpdateDTO dto = new DictItemUpdateDTO();
        dto.setItemLabel("新显示名");
        dto.setSortNo(20);
        dto.setVersion(0);
        dictService.updateItem(ITEM_ID, dto, IDEMPOTENT_KEY);

        ArgumentCaptor<PltDictItem> captor = ArgumentCaptor.forClass(PltDictItem.class);
        verify(dictItemMapper).updateById(captor.capture());
        assertEquals("A", captor.getValue().getItemValue(), "字典值创建后不可修改");
        assertEquals("新显示名", captor.getValue().getItemLabel());
        assertEquals(20, captor.getValue().getSortNo().intValue());
    }

    @Test
    @DisplayName("R-020 全局字典：业务模块新增字典项被拒绝，仅平台模块可维护")
    void businessModuleShouldNotModifyGlobalDict() {
        when(dictTypeMapper.selectById(TYPE_ID)).thenReturn(type(TYPE_ID, MODULE_CONFIG, 1));

        DictItemAddDTO dto = new DictItemAddDTO();
        dto.setDictTypeId(TYPE_ID);
        dto.setItemCode("X");
        dto.setItemValue("X");
        dto.setItemLabel("X");

        BizException exception = assertThrows(BizException.class,
                () -> dictService.addItem(dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DICT_GLOBAL_READONLY.getCode(), exception.getCode());
        verify(dictItemMapper, never()).insert(any(PltDictItem.class));
    }

    @Test
    @DisplayName("R-020 字典项停用：条件更新，字典项不可删除")
    void changeItemEnabledShouldCasUpdate() {
        when(dictItemMapper.selectById(ITEM_ID)).thenReturn(item(ITEM_ID, MODULE_PRODUCT, "A"));
        when(dictTypeMapper.selectById(TYPE_ID)).thenReturn(type(TYPE_ID, MODULE_PRODUCT, 0));
        when(dictItemMapper.casUpdateEnabled(eq(ITEM_ID), eq(1), eq(0), any())).thenReturn(1);

        dictService.changeItemEnabled(ITEM_ID, 0, IDEMPOTENT_KEY);

        verify(dictItemMapper).casUpdateEnabled(eq(ITEM_ID), eq(1), eq(0), any());
        verify(dictItemMapper, never()).deleteById(any(Long.class));
    }

    @Test
    @DisplayName("R-020 字典项启停：状态冲突返回乐观锁冲突")
    void changeItemEnabledShouldRejectOnConflict() {
        when(dictItemMapper.selectById(ITEM_ID)).thenReturn(item(ITEM_ID, MODULE_PRODUCT, "A"));
        when(dictTypeMapper.selectById(TYPE_ID)).thenReturn(type(TYPE_ID, MODULE_PRODUCT, 0));
        when(dictItemMapper.casUpdateEnabled(any(), any(), any(), any())).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> dictService.changeItemEnabled(ITEM_ID, 0, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
    }

    // ==================== R-021 ====================

    @Test
    @DisplayName("R-021 非超管且模块范围未覆盖时回退到网关模块查询")
    void listTypesShouldFallbackToGatewayModuleForNonSuperAdmin() {
        DictTypeQueryDTO query = new DictTypeQueryDTO();
        query.setModuleCode(MODULE_CONFIG);
        when(dictTypeMapper.selectList(any())).thenAnswer(invocation -> {
            assertEquals(MODULE_PRODUCT, ModuleContext.get(), "回退后按网关模块执行隔离查询");
            return List.of();
        });
        when(dictTypeMapper.selectGlobalTypes()).thenReturn(List.of());

        assertTrue(dictService.listTypes(query).isEmpty());
        verify(dictTypeMapper).selectList(any());
    }

    @Test
    @DisplayName("R-021 超管跨模块查询：在目标模块上下文执行并恢复原上下文")
    void listTypesShouldAllowCrossModuleForSuperAdmin() {
        UserContextHolder.setSuperAdmin(true);
        DictTypeQueryDTO query = new DictTypeQueryDTO();
        query.setModuleCode(MODULE_CONFIG);
        when(dictTypeMapper.selectList(any())).thenAnswer(invocation -> {
            assertEquals(MODULE_CONFIG, ModuleContext.get());
            return List.of(type(TYPE_ID, MODULE_CONFIG, 0));
        });
        when(dictTypeMapper.selectGlobalTypes()).thenReturn(List.of());

        List<DictTypeVO> types = dictService.listTypes(query);

        assertEquals(1, types.size());
        assertEquals(MODULE_CONFIG, types.get(0).getModuleCode());
        assertEquals(MODULE_PRODUCT, ModuleContext.get(), "跨模块查询结束后须恢复原模块上下文");
    }

    @Test
    @DisplayName("R-021 全局字典在业务模块展示为只读")
    void globalDictShouldBeReadonlyForBusinessModule() {
        DictTypeQueryDTO query = new DictTypeQueryDTO();
        when(dictTypeMapper.selectList(any())).thenReturn(List.of(type(TYPE_ID, MODULE_PRODUCT, 0)));
        when(dictTypeMapper.selectGlobalTypes()).thenReturn(List.of(
                type(5002L, MODULE_CONFIG, 1), type(TYPE_ID, MODULE_PRODUCT, 0)));

        List<DictTypeVO> types = dictService.listTypes(query);

        assertEquals(2, types.size());
        DictTypeVO global = types.stream().filter(vo -> vo.getId().equals(5002L)).findFirst().orElseThrow();
        assertTrue(global.getReadonly(), "非本模块的全局字典只读");
        DictTypeVO own = types.stream().filter(vo -> vo.getId().equals(TYPE_ID)).findFirst().orElseThrow();
        assertFalse(own.getReadonly());
    }

    @Test
    @DisplayName("R-021 业务模块读取全局字典：显式旁路查询并恢复原模块上下文")
    void listItemsShouldReadGlobalDictAcrossModules() {
        when(dictTypeMapper.selectOne(any())).thenReturn(null, type(TYPE_ID, MODULE_CONFIG, 1));
        when(dictItemMapper.selectList(any())).thenReturn(List.of(item(ITEM_ID, MODULE_CONFIG, "A")));

        List<DictItemVO> items = dictService.listItems("ORG_TYPE", null);

        assertEquals(1, items.size());
        assertEquals("A", items.get(0).getItemValue());
        assertEquals(MODULE_CONFIG, items.get(0).getModuleCode());
        assertEquals(MODULE_PRODUCT, ModuleContext.get(), "跨模块读取结束后须恢复原模块上下文");
        assertFalse(DataScopeInterceptor.isBypassed(), "旁路状态必须随查询结束还原");
    }

    @Test
    @DisplayName("R-021 修改其他模块的模块字典被拒绝")
    void updateTypeShouldRejectOtherModuleDict() {
        when(dictTypeMapper.selectById(TYPE_ID)).thenReturn(type(TYPE_ID, MODULE_CONFIG, 0));

        DictTypeUpdateDTO dto = new DictTypeUpdateDTO();
        dto.setDictTypeName("改名");
        dto.setVersion(0);

        BizException exception = assertThrows(BizException.class,
                () -> dictService.updateType(TYPE_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.MODULE_ACCESS_DENIED.getCode(), exception.getCode());
        verify(dictTypeMapper, never()).updateById(any(PltDictType.class));
    }

    @Test
    @DisplayName("R-021 新增字典类型：归属模块取当前上下文")
    void addTypeShouldBindCurrentModule() {
        when(dictTypeMapper.countByCode(eq(MODULE_PRODUCT), eq("BIZ_KIND"), eq(0L))).thenReturn(0L);

        dictService.addType(typeAddDTO("BIZ_KIND"), IDEMPOTENT_KEY);

        ArgumentCaptor<PltDictType> captor = ArgumentCaptor.forClass(PltDictType.class);
        verify(dictTypeMapper).insert(captor.capture());
        assertEquals(MODULE_PRODUCT, captor.getValue().getModuleCode());
        assertEquals(0, captor.getValue().getGlobalFlag().intValue());
        assertEquals("ENABLED", captor.getValue().getStatus());
    }

    @Test
    @DisplayName("R-021 新增字典类型：模块内编码重复被拒绝")
    void addTypeShouldRejectDuplicatedCode() {
        when(dictTypeMapper.countByCode(eq(MODULE_PRODUCT), eq("BIZ_KIND"), eq(0L))).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> dictService.addType(typeAddDTO("BIZ_KIND"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DICT_TYPE_DUPLICATED.getCode(), exception.getCode());
    }

    private com.target.ydbank.config.platform.dto.DictTypeAddDTO typeAddDTO(String code) {
        com.target.ydbank.config.platform.dto.DictTypeAddDTO dto =
                new com.target.ydbank.config.platform.dto.DictTypeAddDTO();
        dto.setDictTypeCode(code);
        dto.setDictTypeName("业务分类");
        return dto;
    }

    private PltDictType type(Long typeId, String moduleCode, int globalFlag) {
        PltDictType type = new PltDictType();
        type.setId(typeId);
        type.setModuleCode(moduleCode);
        type.setDictTypeCode("ORG_TYPE");
        type.setDictTypeName("机构类型");
        type.setGlobalFlag(globalFlag);
        type.setStatus("ENABLED");
        type.setVersion(0);
        type.setDelFlag(0);
        return type;
    }

    private PltDictItem item(Long itemId, String moduleCode, String itemValue) {
        PltDictItem item = new PltDictItem();
        item.setId(itemId);
        item.setModuleCode(moduleCode);
        item.setDictTypeId(TYPE_ID);
        item.setItemCode("INTERNAL");
        item.setItemValue(itemValue);
        item.setItemLabel("内部机构");
        item.setSortNo(10);
        item.setEnabledFlag(1);
        item.setVersion(0);
        item.setDelFlag(0);
        return item;
    }
}
