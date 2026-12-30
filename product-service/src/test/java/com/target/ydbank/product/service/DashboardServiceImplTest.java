package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.dto.DashboardVO;
import com.target.ydbank.product.dto.NameCountVO;
import com.target.ydbank.product.entity.PrdAuditLog;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.mapper.PrdAuditLogMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.ProductConstants;
import com.target.ydbank.product.support.UserContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 产品看板单元测试：总数、状态与类型分布、本期新增、待审批、即将到期与最近操作动态。
 */
@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {

    private static final Long USER_ID = 1001L;

    @Mock
    private PrdProductMapper prdProductMapper;

    @Mock
    private PrdTypeMapper prdTypeMapper;

    @Mock
    private PrdAuditLogMapper prdAuditLogMapper;

    private DashboardServiceImpl dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardServiceImpl(prdProductMapper, prdTypeMapper, prdAuditLogMapper);
        UserContextHolder.set(USER_ID);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
        UserContextHolder.setSuperAdmin(false);
    }

    @Test
    @DisplayName("普通用户看板仅统计本人产品，操作动态按操作人过滤")
    void overviewForNormalUser() {
        when(prdProductMapper.selectCount(any())).thenReturn(10L, 3L, 2L, 7L);
        when(prdProductMapper.countGroupByStatus(USER_ID)).thenReturn(List.of(nameCount("ON_SHELF", 4L)));
        when(prdProductMapper.countGroupByTypeCode(USER_ID)).thenReturn(List.of(nameCount("DEP_REGULAR", 4L)));
        when(prdTypeMapper.selectList(any())).thenReturn(List.of(type()));
        when(prdAuditLogMapper.selectRecent(ProductConstants.MODULE_CODE, 50)).thenReturn(List.of(
                auditLog("SHELF", USER_ID), auditLog("CHANGE_SUBMIT", 9999L)));

        DashboardVO vo = dashboardService.overview();

        assertEquals(10L, vo.getTotalCount());
        assertEquals(3L, vo.getNewCount());
        assertEquals(2L, vo.getPendingApprovalCount());
        assertEquals(7L, vo.getExpiringCount());
        assertEquals(1, vo.getStatusDistribution().size());
        assertEquals("定期存款", vo.getTypeDistribution().get(0).getName());
        assertEquals(1, vo.getRecentOperations().size());
        assertEquals("SHELF", vo.getRecentOperations().get(0).getOperateType());
    }

    @Test
    @DisplayName("超级管理员看板统计全量产品")
    void overviewForSuperAdmin() {
        UserContextHolder.setSuperAdmin(true);
        when(prdProductMapper.selectCount(any())).thenReturn(20L, 5L, 4L, 6L);
        when(prdProductMapper.countGroupByStatus(isNull())).thenReturn(List.of(nameCount("OFF_SHELF", 2L)));
        when(prdProductMapper.countGroupByTypeCode(isNull())).thenReturn(List.of(nameCount("DEP_REGULAR", 2L)));
        when(prdTypeMapper.selectList(any())).thenReturn(List.of(type()));
        when(prdAuditLogMapper.selectRecent(ProductConstants.MODULE_CODE, 50))
                .thenReturn(List.of(auditLog("CHANGE_FORCE", 9999L)));

        DashboardVO vo = dashboardService.overview();

        assertEquals(20L, vo.getTotalCount());
        assertEquals(1, vo.getRecentOperations().size());
        verify(prdProductMapper).countGroupByStatus(isNull());
    }

    @Test
    @DisplayName("未认证用户不可查看看板")
    void overviewRequiresAuthentication() {
        UserContextHolder.clear();

        BizException ex = assertThrows(BizException.class, () -> dashboardService.overview());

        assertEquals(ErrorCode.UNAUTHENTICATED, ex.getErrorCode());
    }

    private NameCountVO nameCount(String name, Long total) {
        NameCountVO vo = new NameCountVO();
        vo.setName(name);
        vo.setTotal(total);
        return vo;
    }

    private PrdType type() {
        PrdType type = new PrdType();
        type.setId(7101L);
        type.setProdTypeCode("DEP_REGULAR");
        type.setProdTypeName("定期存款");
        return type;
    }

    private PrdAuditLog auditLog(String operateType, Long operatorId) {
        PrdAuditLog auditLog = new PrdAuditLog();
        auditLog.setId(1L);
        auditLog.setOperateType(operateType);
        auditLog.setOperatorId(operatorId);
        auditLog.setOperateTime(LocalDateTime.now());
        return auditLog;
    }
}
