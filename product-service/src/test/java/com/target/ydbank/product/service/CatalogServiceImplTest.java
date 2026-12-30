package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.convert.CatalogConvert;
import com.target.ydbank.product.dto.CatalogAddDTO;
import com.target.ydbank.product.dto.CatalogUpdateDTO;
import com.target.ydbank.product.entity.PrdCatalog;
import com.target.ydbank.product.mapper.PrdCatalogMapper;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 产品目录单元测试：编码唯一、层级与层级路径推导、编码不可修改、状态条件更新。
 */
@ExtendWith(MockitoExtension.class)
class CatalogServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-catalog-001";

    private static final Long PARENT_ID = 8001L;

    @Mock
    private PrdCatalogMapper prdCatalogMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final CatalogConvert catalogConvert = Mappers.getMapper(CatalogConvert.class);

    private CatalogServiceImpl catalogService;

    @BeforeEach
    void setUp() {
        catalogService = new CatalogServiceImpl(prdCatalogMapper, catalogConvert, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    @Test
    @DisplayName("新增：根目录层级为 1，层级路径以自身 ID 为节点")
    void addRootCatalogShouldBuildPath() {
        when(prdCatalogMapper.countByCatalogCode("DEPOSIT_ROOT")).thenReturn(0L);

        Long catalogId = catalogService.add(addDTO("DEPOSIT_ROOT", null), IDEMPOTENT_KEY);

        ArgumentCaptor<PrdCatalog> captor = ArgumentCaptor.forClass(PrdCatalog.class);
        verify(prdCatalogMapper).insert(captor.capture());
        assertEquals(catalogId, captor.getValue().getId());
        assertEquals(1, captor.getValue().getCatalogLevel().intValue());
        assertEquals("/" + catalogId, captor.getValue().getCatalogPath());
        assertEquals("ENABLED", captor.getValue().getStatus());
    }

    @Test
    @DisplayName("新增：子目录层级与层级路径按上级目录推导")
    void addChildCatalogShouldAppendToParentPath() {
        PrdCatalog parent = catalog(PARENT_ID, 1, "/" + PARENT_ID);
        when(prdCatalogMapper.countByCatalogCode("DEPOSIT_CHILD")).thenReturn(0L);
        when(prdCatalogMapper.selectById(PARENT_ID)).thenReturn(parent);

        Long catalogId = catalogService.add(addDTO("DEPOSIT_CHILD", PARENT_ID), IDEMPOTENT_KEY);

        ArgumentCaptor<PrdCatalog> captor = ArgumentCaptor.forClass(PrdCatalog.class);
        verify(prdCatalogMapper).insert(captor.capture());
        assertEquals(2, captor.getValue().getCatalogLevel().intValue());
        assertEquals("/" + PARENT_ID + "/" + catalogId, captor.getValue().getCatalogPath());
    }

    @Test
    @DisplayName("新增：目录编码重复即拒绝")
    void addShouldRejectDuplicatedCode() {
        when(prdCatalogMapper.countByCatalogCode("DEPOSIT_ROOT")).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> catalogService.add(addDTO("DEPOSIT_ROOT", null), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_CATALOG_CODE_DUPLICATED.getCode(), exception.getCode());
        verify(prdCatalogMapper, never()).insert(any(PrdCatalog.class));
    }

    @Test
    @DisplayName("修改：目录编码与上级目录请求值被忽略")
    void updateShouldIgnoreCodeAndParent() {
        PrdCatalog existing = catalog(PARENT_ID, 1, "/" + PARENT_ID);
        when(prdCatalogMapper.selectById(PARENT_ID)).thenReturn(existing);
        when(prdCatalogMapper.updateById(any(PrdCatalog.class))).thenReturn(1);

        CatalogUpdateDTO dto = new CatalogUpdateDTO();
        dto.setCatalogName("存款产品");
        dto.setSortNo(20);
        dto.setVersion(0);
        catalogService.update(PARENT_ID, dto, IDEMPOTENT_KEY);

        ArgumentCaptor<PrdCatalog> captor = ArgumentCaptor.forClass(PrdCatalog.class);
        verify(prdCatalogMapper).updateById(captor.capture());
        assertEquals("DEPOSIT_ROOT", captor.getValue().getCatalogCode());
        assertEquals("存款产品", captor.getValue().getCatalogName());
        assertTrue(captor.getValue().getCatalogPath().startsWith("/"));
    }

    @Test
    @DisplayName("停用：条件更新未命中旧状态即并发冲突")
    void disableShouldUseCasUpdate() {
        when(prdCatalogMapper.selectById(PARENT_ID)).thenReturn(catalog(PARENT_ID, 1, "/" + PARENT_ID));
        when(prdCatalogMapper.casUpdateStatus(PARENT_ID, "ENABLED", "DISABLED", null)).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> catalogService.disable(PARENT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
    }

    private PrdCatalog catalog(Long id, int level, String path) {
        PrdCatalog catalog = new PrdCatalog();
        catalog.setId(id);
        catalog.setCatalogCode("DEPOSIT_ROOT");
        catalog.setCatalogName("存款产品");
        catalog.setCatalogPath(path);
        catalog.setCatalogLevel(level);
        catalog.setSortNo(10);
        catalog.setStatus("ENABLED");
        catalog.setVersion(0);
        catalog.setDelFlag(0);
        return catalog;
    }

    private CatalogAddDTO addDTO(String catalogCode, Long parentId) {
        CatalogAddDTO dto = new CatalogAddDTO();
        dto.setCatalogCode(catalogCode);
        dto.setCatalogName("存款产品");
        dto.setParentId(parentId);
        dto.setSortNo(10);
        return dto;
    }
}
