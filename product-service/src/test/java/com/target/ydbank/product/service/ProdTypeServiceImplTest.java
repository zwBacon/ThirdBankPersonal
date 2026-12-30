package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.convert.ProdTypeConvert;
import com.target.ydbank.product.dto.ProdTypeAddDTO;
import com.target.ydbank.product.dto.ProdTypeUpdateDTO;
import com.target.ydbank.product.entity.PrdType;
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
 * 产品类型管理单元测试：编码唯一、第一阶段启停策略、状态条件更新与乐观锁。
 */
@ExtendWith(MockitoExtension.class)
class ProdTypeServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-key-001";

    @Mock
    private PrdTypeMapper prdTypeMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final ProdTypeConvert prodTypeConvert = Mappers.getMapper(ProdTypeConvert.class);

    private ProdTypeServiceImpl prodTypeService;

    @BeforeEach
    void setUp() {
        prodTypeService = new ProdTypeServiceImpl(prdTypeMapper, prodTypeConvert, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    @Test
    @DisplayName("新增：产品类型编码重复即拒绝，失败释放幂等键")
    void addShouldRejectDuplicatedTypeCode() {
        when(prdTypeMapper.countByTypeCode("CURRENT_DEPOSIT")).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> prodTypeService.add(addDTO("CURRENT_DEPOSIT", "活期存款", "DEPOSIT"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_TYPE_CODE_DUPLICATED.getCode(), exception.getCode());
        verify(prdTypeMapper, never()).insert(any(PrdType.class));
        verify(redisTemplate).delete(anyString());
    }

    @Test
    @DisplayName("新增：存款类默认启用，字段定义版本游标初始化为 1")
    void addDepositTypeShouldBeEnabled() {
        when(prdTypeMapper.countByTypeCode("CURRENT_DEPOSIT")).thenReturn(0L);

        Long prodTypeId = prodTypeService.add(addDTO("CURRENT_DEPOSIT", "活期存款", "DEPOSIT"), IDEMPOTENT_KEY);

        ArgumentCaptor<PrdType> captor = ArgumentCaptor.forClass(PrdType.class);
        verify(prdTypeMapper).insert(captor.capture());
        PrdType saved = captor.getValue();
        assertNotNull(prodTypeId);
        assertEquals(prodTypeId, saved.getId());
        assertEquals("DEPOSIT", saved.getCategory());
        assertEquals("ENABLED", saved.getStatus());
        assertEquals(1, saved.getFieldVersion().intValue());
    }

    @Test
    @DisplayName("新增：理财类仅保留结构，创建即停用")
    void addFinanceTypeShouldBeDisabled() {
        when(prdTypeMapper.countByTypeCode("WEALTH_MANAGE")).thenReturn(0L);

        prodTypeService.add(addDTO("WEALTH_MANAGE", "理财产品", "FINANCE"), IDEMPOTENT_KEY);

        ArgumentCaptor<PrdType> captor = ArgumentCaptor.forClass(PrdType.class);
        verify(prdTypeMapper).insert(captor.capture());
        assertEquals("FINANCE", captor.getValue().getCategory());
        assertEquals("DISABLED", captor.getValue().getStatus());
    }

    @Test
    @DisplayName("启用：理财类产品类型第一阶段不可启用")
    void enableShouldRejectFinanceType() {
        PrdType finance = prodType(7103L, "WEALTH_MANAGE", "FINANCE", "DISABLED");
        when(prdTypeMapper.selectById(7103L)).thenReturn(finance);

        BizException exception = assertThrows(BizException.class,
                () -> prodTypeService.enable(7103L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_TYPE_FINANCE_DISABLED.getCode(), exception.getCode());
        verify(prdTypeMapper, never()).casUpdateStatus(any(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("停用：条件更新旧状态为启用，未命中即并发冲突")
    void disableShouldUseCasUpdate() {
        when(prdTypeMapper.selectById(7101L)).thenReturn(prodType(7101L, "CURRENT_DEPOSIT", "DEPOSIT", "ENABLED"));
        when(prdTypeMapper.casUpdateStatus(7101L, "ENABLED", "DISABLED", null)).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> prodTypeService.disable(7101L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
        verify(prdTypeMapper).casUpdateStatus(7101L, "ENABLED", "DISABLED", null);
    }

    @Test
    @DisplayName("停用：已停用时直接幂等返回，不再更新")
    void disableShouldSkipWhenAlreadyDisabled() {
        when(prdTypeMapper.selectById(7101L)).thenReturn(prodType(7101L, "CURRENT_DEPOSIT", "DEPOSIT", "DISABLED"));

        prodTypeService.disable(7101L, IDEMPOTENT_KEY);

        verify(prdTypeMapper, never()).casUpdateStatus(any(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("修改：编码与产品大类不可修改，字段定义版本游标不变")
    void updateShouldIgnoreCodeAndCategory() {
        when(prdTypeMapper.selectById(7101L)).thenReturn(prodType(7101L, "CURRENT_DEPOSIT", "DEPOSIT", "ENABLED"));
        when(prdTypeMapper.updateById(any(PrdType.class))).thenReturn(1);

        ProdTypeUpdateDTO dto = new ProdTypeUpdateDTO();
        dto.setProdTypeCode("CURRENT_DEPOSIT_NEW");
        dto.setProdTypeName("活期存款（新）");
        dto.setCategory("FINANCE");
        dto.setSortNo(30);
        dto.setVersion(2);
        prodTypeService.update(7101L, dto, IDEMPOTENT_KEY);

        ArgumentCaptor<PrdType> captor = ArgumentCaptor.forClass(PrdType.class);
        verify(prdTypeMapper).updateById(captor.capture());
        PrdType updated = captor.getValue();
        assertEquals("CURRENT_DEPOSIT", updated.getProdTypeCode());
        assertEquals("DEPOSIT", updated.getCategory());
        assertEquals("活期存款（新）", updated.getProdTypeName());
        assertEquals(3, updated.getFieldVersion().intValue());
    }

    @Test
    @DisplayName("修改：乐观锁未命中即并发冲突")
    void updateShouldFailOnOptimisticLockConflict() {
        when(prdTypeMapper.selectById(7101L)).thenReturn(prodType(7101L, "CURRENT_DEPOSIT", "DEPOSIT", "ENABLED"));
        when(prdTypeMapper.updateById(any(PrdType.class))).thenReturn(0);

        ProdTypeUpdateDTO dto = new ProdTypeUpdateDTO();
        dto.setProdTypeName("活期存款（新）");
        dto.setVersion(2);

        BizException exception = assertThrows(BizException.class,
                () -> prodTypeService.update(7101L, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
    }

    private ProdTypeAddDTO addDTO(String prodTypeCode, String prodTypeName, String category) {
        ProdTypeAddDTO dto = new ProdTypeAddDTO();
        dto.setProdTypeCode(prodTypeCode);
        dto.setProdTypeName(prodTypeName);
        dto.setCategory(category);
        dto.setSortNo(10);
        return dto;
    }

    private PrdType prodType(Long id, String prodTypeCode, String category, String status) {
        PrdType type = new PrdType();
        type.setId(id);
        type.setProdTypeCode(prodTypeCode);
        type.setProdTypeName("产品类型" + id);
        type.setCategory(category);
        type.setFieldVersion(3);
        type.setSortNo(10);
        type.setStatus(status);
        type.setVersion(2);
        type.setDelFlag(0);
        return type;
    }
}
