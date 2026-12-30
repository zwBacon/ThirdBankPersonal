package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.dto.ShelfPlanCreateDTO;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductChannel;
import com.target.ydbank.product.entity.PrdProductShelfLog;
import com.target.ydbank.product.entity.PrdProductShelfPlan;
import com.target.ydbank.product.enums.ProductStatus;
import com.target.ydbank.product.enums.PublishStatus;
import com.target.ydbank.product.enums.ShelfPlanAction;
import com.target.ydbank.product.enums.ShelfPlanStatus;
import com.target.ydbank.product.enums.ShelfStatus;
import com.target.ydbank.product.mapper.PrdProductChannelMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdProductSaleOrgMapper;
import com.target.ydbank.product.mapper.PrdProductShelfLogMapper;
import com.target.ydbank.product.mapper.PrdProductShelfPlanMapper;
import com.target.ydbank.product.support.ProductAuditLogger;
import com.target.ydbank.product.support.UserContextHolder;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 上下架管理单元测试：R-033 仅发行审批通过可上架、R-034 状态条件更新冲突、
 * R-035 幂等键、渠道与机构门禁、发行日期校验、下架渠道下线与定时计划执行。
 */
@ExtendWith(MockitoExtension.class)
class ShelfServiceImplTest {

    private static final Long USER_ID = 1001L;

    private static final Long PRODUCT_ID = 9001L;

    private static final String IDEMPOTENT_KEY = "idem-shelf-001";

    @Mock
    private PrdProductMapper prdProductMapper;

    @Mock
    private PrdProductChannelMapper prdProductChannelMapper;

    @Mock
    private PrdProductSaleOrgMapper prdProductSaleOrgMapper;

    @Mock
    private PrdProductShelfLogMapper prdProductShelfLogMapper;

    @Mock
    private PrdProductShelfPlanMapper prdProductShelfPlanMapper;

    @Mock
    private ProductAuditLogger productAuditLogger;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ShelfServiceImpl shelfService;

    @BeforeEach
    void setUp() {
        shelfService = new ShelfServiceImpl(prdProductMapper, prdProductChannelMapper, prdProductSaleOrgMapper,
                prdProductShelfLogMapper, prdProductShelfPlanMapper, productAuditLogger, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        UserContextHolder.set(USER_ID);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("R-033：未发行审批通过的产品不可上架")
    void shelfRejectedForNotIssueApproved() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ISSUE_FILLING.name()));

        BizException ex = assertThrows(BizException.class, () -> shelfService.shelf(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_SHELF_FORBIDDEN, ex.getErrorCode());
        verify(prdProductMapper, never()).casUpdateShelf(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("上架前校验渠道配置：无已发布渠道即拒绝")
    void shelfRejectedWithoutPublishedChannel() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ISSUE_APPROVED.name()));
        when(prdProductChannelMapper.countPublished(PRODUCT_ID)).thenReturn(0L);

        BizException ex = assertThrows(BizException.class, () -> shelfService.shelf(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_SHELF_CHANNEL_MISSING, ex.getErrorCode());
    }

    @Test
    @DisplayName("上架前校验可售机构：未配置机构即拒绝")
    void shelfRejectedWithoutSaleOrg() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ISSUE_APPROVED.name()));
        when(prdProductChannelMapper.countPublished(PRODUCT_ID)).thenReturn(1L);
        when(prdProductSaleOrgMapper.countByProduct(PRODUCT_ID)).thenReturn(0L);

        BizException ex = assertThrows(BizException.class, () -> shelfService.shelf(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_SHELF_ORG_MISSING, ex.getErrorCode());
    }

    @Test
    @DisplayName("上架前校验发行日期：不在发行区间即拒绝")
    void shelfRejectedOutsideSalePeriod() {
        PrdProduct product = product(ProductStatus.ISSUE_APPROVED.name());
        product.setSaleStartDate(LocalDate.now().plusDays(1));
        product.setSaleEndDate(LocalDate.now().plusDays(10));
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product);
        when(prdProductChannelMapper.countPublished(PRODUCT_ID)).thenReturn(1L);
        when(prdProductSaleOrgMapper.countByProduct(PRODUCT_ID)).thenReturn(1L);

        BizException ex = assertThrows(BizException.class, () -> shelfService.shelf(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_SHELF_DATE_INVALID, ex.getErrorCode());
    }

    @Test
    @DisplayName("R-034：上架条件更新冲突返回 409")
    void shelfRejectedOnConcurrentUpdate() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ISSUE_APPROVED.name()));
        when(prdProductChannelMapper.countPublished(PRODUCT_ID)).thenReturn(1L);
        when(prdProductSaleOrgMapper.countByProduct(PRODUCT_ID)).thenReturn(1L);
        when(prdProductMapper.casUpdateShelf(eq(PRODUCT_ID), eq(ProductStatus.ISSUE_APPROVED.name()),
                eq(ProductStatus.ON_SHELF.name()), any(), eq(ShelfStatus.ON_SHELF.name()), eq(USER_ID)))
                .thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> shelfService.shelf(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_STATE_CONFLICT, ex.getErrorCode());
        verify(prdProductShelfLogMapper, never()).insert(any(PrdProductShelfLog.class));
    }

    @Test
    @DisplayName("上架成功：写操作记录与审计")
    void shelfSuccess() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ISSUE_APPROVED.name()));
        when(prdProductChannelMapper.countPublished(PRODUCT_ID)).thenReturn(1L);
        when(prdProductSaleOrgMapper.countByProduct(PRODUCT_ID)).thenReturn(1L);
        when(prdProductChannelMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(channel("MOBILE")));
        when(prdProductMapper.casUpdateShelf(any(), any(), any(), any(), any(), any())).thenReturn(1);

        shelfService.shelf(PRODUCT_ID, IDEMPOTENT_KEY);

        verify(prdProductShelfLogMapper).insert(any(PrdProductShelfLog.class));
        verify(productAuditLogger).log(eq("SHELF"), eq(ProductAuditLogger.TARGET_PRODUCT),
                eq(String.valueOf(PRODUCT_ID)), eq("稳赢一号"), eq(ShelfStatus.OFF_SHELF.name()),
                eq(ShelfStatus.ON_SHELF.name()), anyString());
    }

    @Test
    @DisplayName("下架成功：产品状态置下架且已发布渠道下线")
    void unshelfSuccess() {
        PrdProduct product = product(ProductStatus.ON_SHELF.name());
        product.setShelfStatus(ShelfStatus.ON_SHELF.name());
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product);
        when(prdProductChannelMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(channel("MOBILE")));
        when(prdProductMapper.casUpdateShelf(eq(PRODUCT_ID), eq(ProductStatus.ON_SHELF.name()),
                eq(ProductStatus.OFF_SHELF.name()), eq(ShelfStatus.ON_SHELF.name()),
                eq(ShelfStatus.OFF_SHELF.name()), eq(USER_ID))).thenReturn(1);

        shelfService.unshelf(PRODUCT_ID, IDEMPOTENT_KEY);

        verify(prdProductChannelMapper).offlinePublished(PRODUCT_ID, USER_ID);
        verify(prdProductShelfLogMapper).insert(any(PrdProductShelfLog.class));
    }

    @Test
    @DisplayName("R-035：重复幂等键拒绝执行")
    void duplicateIdempotentKeyRejected() {
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        BizException ex = assertThrows(BizException.class, () -> shelfService.shelf(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.IDEMPOTENT_CONFLICT, ex.getErrorCode());
        verify(prdProductMapper, never()).selectById(any());
    }

    @Test
    @DisplayName("定时上架计划到期执行成功并回写计划状态")
    void executeDuePlanSuccess() {
        PrdProductShelfPlan plan = new PrdProductShelfPlan();
        plan.setId(5001L);
        plan.setProductId(PRODUCT_ID);
        plan.setPlanAction(ShelfPlanAction.SHELF.name());
        plan.setPlanTime(LocalDateTime.now().minusMinutes(1));
        plan.setStatus(ShelfPlanStatus.PENDING.name());
        when(prdProductShelfPlanMapper.selectDue(any(LocalDateTime.class))).thenReturn(List.of(plan));
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.OFF_SHELF.name()));
        when(prdProductChannelMapper.countPublished(PRODUCT_ID)).thenReturn(1L);
        when(prdProductSaleOrgMapper.countByProduct(PRODUCT_ID)).thenReturn(1L);
        when(prdProductChannelMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(channel("MOBILE")));
        when(prdProductMapper.casUpdateShelf(any(), any(), any(), any(), any(), any())).thenReturn(1);
        when(prdProductShelfPlanMapper.casUpdateStatus(eq(5001L), eq(ShelfPlanStatus.PENDING.name()),
                eq(ShelfPlanStatus.EXECUTED.name()), any(), any(), any())).thenReturn(1);

        int executed = shelfService.executeDuePlans();

        assertEquals(1, executed);
        verify(prdProductShelfPlanMapper).casUpdateStatus(eq(5001L), eq(ShelfPlanStatus.PENDING.name()),
                eq(ShelfPlanStatus.EXECUTED.name()), any(), any(), any());
    }

    @Test
    @DisplayName("定时计划执行失败记录失败原因")
    void executeDuePlanFailed() {
        PrdProductShelfPlan plan = new PrdProductShelfPlan();
        plan.setId(5002L);
        plan.setProductId(PRODUCT_ID);
        plan.setPlanAction(ShelfPlanAction.UNSHELF.name());
        plan.setPlanTime(LocalDateTime.now().minusMinutes(1));
        plan.setStatus(ShelfPlanStatus.PENDING.name());
        when(prdProductShelfPlanMapper.selectDue(any(LocalDateTime.class))).thenReturn(List.of(plan));
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.OFF_SHELF.name()));

        int executed = shelfService.executeDuePlans();

        assertEquals(0, executed);
        verify(prdProductShelfPlanMapper).casUpdateStatus(eq(5002L), eq(ShelfPlanStatus.PENDING.name()),
                eq(ShelfPlanStatus.FAILED.name()), any(), any(), any());
    }

    @Test
    @DisplayName("仅待执行计划可取消，状态冲突返回 40046")
    void cancelPlanStatusConflict() {
        PrdProductShelfPlan plan = new PrdProductShelfPlan();
        plan.setId(5003L);
        plan.setProductId(PRODUCT_ID);
        plan.setStatus(ShelfPlanStatus.PENDING.name());
        when(prdProductShelfPlanMapper.selectById(5003L)).thenReturn(plan);
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ON_SHELF.name()));
        when(prdProductShelfPlanMapper.casUpdateStatus(eq(5003L), eq(ShelfPlanStatus.PENDING.name()),
                eq(ShelfPlanStatus.CANCELED.name()), any(), any(), eq(USER_ID))).thenReturn(0);

        BizException ex = assertThrows(BizException.class,
                () -> shelfService.cancelPlan(5003L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_SHELF_PLAN_STATUS_CONFLICT, ex.getErrorCode());
    }

    @Test
    @DisplayName("定时计划时间须晚于当前时间")
    void scheduleRejectsPastTime() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ON_SHELF.name()));
        ShelfPlanCreateDTO dto = new ShelfPlanCreateDTO();
        dto.setPlanAction(ShelfPlanAction.UNSHELF.name());
        dto.setPlanTime(LocalDateTime.now().minusHours(1));

        BizException ex = assertThrows(BizException.class,
                () -> shelfService.schedule(PRODUCT_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID, ex.getErrorCode());
    }

    private PrdProduct product(String prodStatus) {
        PrdProduct product = new PrdProduct();
        product.setId(PRODUCT_ID);
        product.setProdCode("P9001");
        product.setProdName("稳赢一号");
        product.setProdStatus(prodStatus);
        product.setShelfStatus(ShelfStatus.OFF_SHELF.name());
        product.setOwnerUserId(USER_ID);
        product.setSaleStartDate(LocalDate.now().minusDays(1));
        product.setSaleEndDate(LocalDate.now().plusDays(5));
        return product;
    }

    private PrdProductChannel channel(String channelCode) {
        PrdProductChannel channel = new PrdProductChannel();
        channel.setProductId(PRODUCT_ID);
        channel.setChannelCode(channelCode);
        channel.setChannelName("手机银行");
        channel.setPublishStatus(PublishStatus.PUBLISHED.name());
        return channel;
    }
}
