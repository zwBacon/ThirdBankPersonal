package com.target.ydbank.config.platform.service;

import com.target.ydbank.config.platform.dto.ParamUpdateDTO;
import com.target.ydbank.config.platform.entity.PltParam;
import com.target.ydbank.config.platform.mapper.PltParamMapper;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.ModuleContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 参数管理单元测试：参数键不可改、值可改且留审计，模块隔离（R-021）。
 */
@ExtendWith(MockitoExtension.class)
class PlatformParamServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-param-001";

    private static final String MODULE_PRODUCT = "PRODUCT";

    private static final String MODULE_CONFIG = "CONFIG";

    private static final Long PARAM_ID = 7001L;

    private static final Long OPERATOR_ID = 2501L;

    @Mock
    private PltParamMapper pltParamMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private PlatformParamServiceImpl paramService;

    @BeforeEach
    void setUp() {
        paramService = new PlatformParamServiceImpl(pltParamMapper, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        ModuleContext.set(MODULE_PRODUCT);
        UserContextHolder.set(OPERATOR_ID);
    }

    @AfterEach
    void tearDown() {
        ModuleContext.clear();
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("修改参数值：只更新值并按版本号条件更新，操作人写入审计")
    void updateValueShouldOnlyChangeValue() {
        when(pltParamMapper.selectById(PARAM_ID)).thenReturn(param("BOOLEAN", "1", 1));
        when(pltParamMapper.updateValue(PARAM_ID, "0", 3, OPERATOR_ID)).thenReturn(1);

        ParamUpdateDTO dto = new ParamUpdateDTO();
        dto.setParamValue("0");
        dto.setVersion(3);

        paramService.updateValue(PARAM_ID, dto, IDEMPOTENT_KEY);

        verify(pltParamMapper).updateValue(PARAM_ID, "0", 3, OPERATOR_ID);
        // 参数键不可改：更新语句不含 param_key
        verify(pltParamMapper, never()).updateById(any(PltParam.class));
    }

    @Test
    @DisplayName("修改参数值：只读参数拒绝修改")
    void updateValueShouldRejectReadonlyParam() {
        when(pltParamMapper.selectById(PARAM_ID)).thenReturn(param("TEXT", "x", 0));

        ParamUpdateDTO dto = new ParamUpdateDTO();
        dto.setParamValue("y");
        dto.setVersion(0);

        BizException exception = assertThrows(BizException.class,
                () -> paramService.updateValue(PARAM_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_READONLY.getCode(), exception.getCode());
        verify(pltParamMapper, never()).updateValue(any(), any(), any(), any());
    }

    @Test
    @DisplayName("修改参数值：版本冲突返回乐观锁冲突")
    void updateValueShouldRejectOnVersionConflict() {
        when(pltParamMapper.selectById(PARAM_ID)).thenReturn(param("TEXT", "x", 1));
        when(pltParamMapper.updateValue(any(), any(), any(), any())).thenReturn(0);

        ParamUpdateDTO dto = new ParamUpdateDTO();
        dto.setParamValue("y");
        dto.setVersion(9);

        BizException exception = assertThrows(BizException.class,
                () -> paramService.updateValue(PARAM_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("修改参数值：布尔参数非法取值被拒绝")
    void updateValueShouldValidateBooleanParam() {
        when(pltParamMapper.selectById(PARAM_ID)).thenReturn(param("BOOLEAN", "1", 1));

        ParamUpdateDTO dto = new ParamUpdateDTO();
        dto.setParamValue("maybe");
        dto.setVersion(0);

        BizException exception = assertThrows(BizException.class,
                () -> paramService.updateValue(PARAM_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_VALUE_INVALID.getCode(), exception.getCode());
        verify(pltParamMapper, never()).updateValue(any(), any(), any(), any());
    }

    @Test
    @DisplayName("R-021 参数不存在时返回参数不存在")
    void updateValueShouldRejectUnknownParam() {
        when(pltParamMapper.selectById(PARAM_ID)).thenReturn(null);

        ParamUpdateDTO dto = new ParamUpdateDTO();
        dto.setParamValue("y");
        dto.setVersion(0);

        BizException exception = assertThrows(BizException.class,
                () -> paramService.updateValue(PARAM_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("R-021 非超管且模块范围未覆盖时回退到网关模块查询")
    void listShouldFallbackToGatewayModuleForNonSuperAdmin() {
        when(pltParamMapper.selectList(any())).thenAnswer(invocation -> {
            assertEquals(MODULE_PRODUCT, ModuleContext.get(), "回退后按网关模块执行隔离查询");
            return java.util.List.of();
        });

        assertTrue(paramService.list(MODULE_CONFIG).isEmpty());
        verify(pltParamMapper).selectList(any());
    }

    @Test
    @DisplayName("R-021 超管可跨模块查询参数，且在原上下文执行为隔离条件")
    void listShouldAllowCrossModuleForSuperAdmin() {
        UserContextHolder.setSuperAdmin(true);
        when(pltParamMapper.selectList(any())).thenAnswer(invocation -> {
            assertEquals(MODULE_CONFIG, ModuleContext.get());
            return java.util.List.of(param("TEXT", "x", 1));
        });

        assertEquals(1, paramService.list(MODULE_CONFIG).size());
        assertEquals(MODULE_PRODUCT, ModuleContext.get());
    }

    @Test
    @DisplayName("读取参数值：返回参数当前值，模块内不存在时返回空")
    void getValueShouldReadParamValue() {
        when(pltParamMapper.selectOne(any())).thenReturn(param("TEXT", "ydbank-file", 1));
        assertEquals("ydbank-file", paramService.getValue("ENABLE_PREVIEW"));

        when(pltParamMapper.selectOne(any())).thenReturn(null);
        assertEquals(null, paramService.getValue("UNKNOWN_KEY"));
        verify(pltParamMapper, never()).insert(any(PltParam.class));
    }

    private PltParam param(String paramType, String value, int editableFlag) {
        PltParam param = new PltParam();
        param.setId(PARAM_ID);
        param.setModuleCode(MODULE_PRODUCT);
        param.setParamKey("ENABLE_PREVIEW");
        param.setParamName("是否开启在线预览");
        param.setParamValue(value);
        param.setDefaultValue("1");
        param.setParamType(paramType);
        param.setEditableFlag(editableFlag);
        param.setSortNo(10);
        param.setStatus("ENABLED");
        param.setVersion(3);
        param.setDelFlag(0);
        return param;
    }
}
