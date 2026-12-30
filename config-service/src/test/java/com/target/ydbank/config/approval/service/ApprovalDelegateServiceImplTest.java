package com.target.ydbank.config.approval.service;

import com.target.ydbank.config.approval.dto.DelegateAddDTO;
import com.target.ydbank.config.approval.entity.PltApprovalDelegate;
import com.target.ydbank.config.approval.mapper.PltApprovalDelegateMapper;
import com.target.ydbank.config.org.entity.SysUser;
import com.target.ydbank.config.org.mapper.SysUserMapper;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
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
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 审批委托单元测试：委托期内生效、委托链防环、撤销状态条件更新。
 */
@ExtendWith(MockitoExtension.class)
class ApprovalDelegateServiceImplTest {

    private static final String IDEMPOTENT_KEY = "idem-delegate-001";

    private static final String MODULE_PRODUCT = "PRODUCT";

    @Mock
    private PltApprovalDelegateMapper pltApprovalDelegateMapper;

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ApprovalDelegateServiceImpl delegateService;

    @BeforeEach
    void setUp() {
        delegateService = new ApprovalDelegateServiceImpl(pltApprovalDelegateMapper, sysUserMapper, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        ModuleContext.set(MODULE_PRODUCT);
        UserContextHolder.set(1L);
    }

    @AfterEach
    void tearDown() {
        ModuleContext.clear();
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("新增委托：委托期内生效，状态为 ENABLED")
    void addShouldCreateEnabledDelegate() {
        when(sysUserMapper.selectById(1L)).thenReturn(user(1L));
        when(sysUserMapper.selectById(2L)).thenReturn(user(2L));
        when(pltApprovalDelegateMapper.selectList(any())).thenReturn(List.of());

        delegateService.add(addDTO(2L), IDEMPOTENT_KEY);

        ArgumentCaptor<PltApprovalDelegate> captor = ArgumentCaptor.forClass(PltApprovalDelegate.class);
        verify(pltApprovalDelegateMapper).insert(captor.capture());
        assertEquals(MODULE_PRODUCT, captor.getValue().getModuleCode());
        assertEquals("ENABLED", captor.getValue().getStatus());
        assertEquals(1L, captor.getValue().getDelegatorId().longValue());
    }

    @Test
    @DisplayName("委托链成环时拒绝新增委托")
    void addShouldRejectCyclicDelegateChain() {
        when(sysUserMapper.selectById(1L)).thenReturn(user(1L));
        when(sysUserMapper.selectById(2L)).thenReturn(user(2L));
        PltApprovalDelegate existing = new PltApprovalDelegate();
        existing.setDelegatorId(2L);
        existing.setDelegateeId(1L);
        when(pltApprovalDelegateMapper.selectList(any())).thenReturn(List.of(existing));

        BizException exception = assertThrows(BizException.class,
                () -> delegateService.add(addDTO(2L), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DELEGATE_CYCLE.getCode(), exception.getCode());
        verify(pltApprovalDelegateMapper, never()).insert(any(PltApprovalDelegate.class));
    }

    @Test
    @DisplayName("委托人与被委托人不可相同")
    void addShouldRejectSelfDelegate() {
        BizException exception = assertThrows(BizException.class,
                () -> delegateService.add(addDTO(1L), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
        verify(sysUserMapper, never()).selectById(any());
    }

    @Test
    @DisplayName("结束日期早于开始日期时拒绝")
    void addShouldRejectInvalidPeriod() {
        DelegateAddDTO dto = addDTO(2L);
        dto.setEndDate(dto.getStartDate().minusDays(1));

        BizException exception = assertThrows(BizException.class,
                () -> delegateService.add(dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("撤销委托：状态条件更新为 REVOKED")
    void revokeShouldUseCasUpdate() {
        PltApprovalDelegate existing = new PltApprovalDelegate();
        existing.setId(5L);
        existing.setStatus("ENABLED");
        when(pltApprovalDelegateMapper.selectById(5L)).thenReturn(existing);
        when(pltApprovalDelegateMapper.casUpdateStatus(5L, "ENABLED", "REVOKED", 1L)).thenReturn(1);

        delegateService.revoke(5L, IDEMPOTENT_KEY);

        verify(pltApprovalDelegateMapper).casUpdateStatus(5L, "ENABLED", "REVOKED", 1L);
    }

    private DelegateAddDTO addDTO(Long delegateeId) {
        DelegateAddDTO dto = new DelegateAddDTO();
        dto.setDelegateeId(delegateeId);
        dto.setBizType("PRODUCT_CREATE");
        dto.setStartDate(LocalDate.now());
        dto.setEndDate(LocalDate.now().plusDays(7));
        return dto;
    }

    private SysUser user(Long userId) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setRealName("用户" + userId);
        user.setStatus("ENABLED");
        return user;
    }
}
