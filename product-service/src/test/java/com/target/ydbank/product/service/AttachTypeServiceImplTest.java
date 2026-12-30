package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.convert.AttachTypeConvert;
import com.target.ydbank.product.dto.AttachTypeAddDTO;
import com.target.ydbank.product.dto.AttachTypeUpdateDTO;
import com.target.ydbank.product.entity.PrdAttachType;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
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
 * 附件类型管理单元测试：同类型内编码唯一、默认标志、编码不可修改、状态条件更新。
 */
@ExtendWith(MockitoExtension.class)
class AttachTypeServiceImplTest {

    private static final Long TYPE_ID = 7101L;

    private static final String IDEMPOTENT_KEY = "idem-key-001";

    @Mock
    private PrdAttachTypeMapper prdAttachTypeMapper;

    @Mock
    private PrdTypeMapper prdTypeMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final AttachTypeConvert attachTypeConvert = Mappers.getMapper(AttachTypeConvert.class);

    private AttachTypeServiceImpl attachTypeService;

    @BeforeEach
    void setUp() {
        attachTypeService = new AttachTypeServiceImpl(prdAttachTypeMapper, prdTypeMapper, attachTypeConvert,
                redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    @Test
    @DisplayName("新增：所属产品类型不存在即拒绝")
    void addShouldRejectMissingProdType() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(null);

        BizException exception = assertThrows(BizException.class,
                () -> attachTypeService.add(addDTO("ATT_PROSPECTUS", "产品说明书"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_TYPE_NOT_FOUND.getCode(), exception.getCode());
        verify(prdAttachTypeMapper, never()).insert(any(PrdAttachType.class));
    }

    @Test
    @DisplayName("新增：同一产品类型下附件编码重复即拒绝")
    void addShouldRejectDuplicatedAttachCode() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType());
        when(prdAttachTypeMapper.countByAttachCode(TYPE_ID, "ATT_PROSPECTUS")).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> attachTypeService.add(addDTO("ATT_PROSPECTUS", "产品说明书"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.ATTACH_TYPE_CODE_DUPLICATED.getCode(), exception.getCode());
        verify(prdAttachTypeMapper, never()).insert(any(PrdAttachType.class));
    }

    @Test
    @DisplayName("新增：缺省标志置 0，附件类型默认启用")
    void addShouldApplyDefaults() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType());
        when(prdAttachTypeMapper.countByAttachCode(TYPE_ID, "ATT_AGREEMENT")).thenReturn(0L);

        Long attachTypeId = attachTypeService.add(addDTO("ATT_AGREEMENT", "产品协议"), IDEMPOTENT_KEY);

        ArgumentCaptor<PrdAttachType> captor = ArgumentCaptor.forClass(PrdAttachType.class);
        verify(prdAttachTypeMapper).insert(captor.capture());
        PrdAttachType saved = captor.getValue();
        assertNotNull(attachTypeId);
        assertEquals(attachTypeId, saved.getId());
        assertEquals(TYPE_ID, saved.getProdTypeId());
        assertEquals(0, saved.getRequiredFlag().intValue());
        assertEquals(0, saved.getGenerableFlag().intValue());
        assertEquals("ENABLED", saved.getStatus());
    }

    @Test
    @DisplayName("修改：附件编码与所属产品类型请求值被忽略")
    void updateShouldIgnoreAttachCode() {
        PrdAttachType existing = attachType(7201L, "ATT_PROSPECTUS", "ENABLED");
        when(prdAttachTypeMapper.selectById(7201L)).thenReturn(existing);
        when(prdAttachTypeMapper.updateById(any(PrdAttachType.class))).thenReturn(1);

        AttachTypeUpdateDTO dto = new AttachTypeUpdateDTO();
        dto.setAttachCode("ATT_OTHER");
        dto.setAttachName("产品说明书（新）");
        dto.setRequiredFlag(1);
        dto.setGenerableFlag(1);
        dto.setSortNo(20);
        dto.setVersion(0);
        attachTypeService.update(7201L, dto, IDEMPOTENT_KEY);

        ArgumentCaptor<PrdAttachType> captor = ArgumentCaptor.forClass(PrdAttachType.class);
        verify(prdAttachTypeMapper).updateById(captor.capture());
        assertEquals("ATT_PROSPECTUS", captor.getValue().getAttachCode());
        assertEquals(TYPE_ID, captor.getValue().getProdTypeId());
        assertEquals("产品说明书（新）", captor.getValue().getAttachName());
        assertEquals(1, captor.getValue().getGenerableFlag().intValue());
    }

    @Test
    @DisplayName("停用：条件更新旧状态为启用，未命中即并发冲突")
    void disableShouldUseCasUpdate() {
        when(prdAttachTypeMapper.selectById(7201L)).thenReturn(attachType(7201L, "ATT_PROSPECTUS", "ENABLED"));
        when(prdAttachTypeMapper.casUpdateStatus(7201L, "ENABLED", "DISABLED", null)).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> attachTypeService.disable(7201L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("启用：条件更新旧状态为停用")
    void enableShouldUseCasUpdate() {
        when(prdAttachTypeMapper.selectById(7201L)).thenReturn(attachType(7201L, "ATT_PROSPECTUS", "DISABLED"));
        when(prdAttachTypeMapper.casUpdateStatus(7201L, "DISABLED", "ENABLED", null)).thenReturn(1);

        attachTypeService.enable(7201L, IDEMPOTENT_KEY);

        verify(prdAttachTypeMapper).casUpdateStatus(7201L, "DISABLED", "ENABLED", null);
    }

    private PrdType prodType() {
        PrdType type = new PrdType();
        type.setId(TYPE_ID);
        type.setProdTypeCode("CURRENT_DEPOSIT");
        type.setProdTypeName("活期存款");
        type.setCategory("DEPOSIT");
        type.setFieldVersion(1);
        type.setStatus("ENABLED");
        type.setVersion(0);
        type.setDelFlag(0);
        return type;
    }

    private PrdAttachType attachType(Long id, String attachCode, String status) {
        PrdAttachType attachType = new PrdAttachType();
        attachType.setId(id);
        attachType.setProdTypeId(TYPE_ID);
        attachType.setAttachCode(attachCode);
        attachType.setAttachName("产品说明书");
        attachType.setRequiredFlag(1);
        attachType.setGenerableFlag(1);
        attachType.setSortNo(10);
        attachType.setStatus(status);
        attachType.setVersion(0);
        attachType.setDelFlag(0);
        return attachType;
    }

    private AttachTypeAddDTO addDTO(String attachCode, String attachName) {
        AttachTypeAddDTO dto = new AttachTypeAddDTO();
        dto.setProdTypeId(TYPE_ID);
        dto.setAttachCode(attachCode);
        dto.setAttachName(attachName);
        dto.setSortNo(10);
        return dto;
    }
}
