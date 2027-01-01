package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.iam.core.contract.dto.ApprovalSubmitCommand;
import com.target.ydbank.product.dto.ChangeInitiateDTO;
import com.target.ydbank.product.dto.ChangeItemDTO;
import com.target.ydbank.product.dto.ChangeSubmitDTO;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductExt;
import com.target.ydbank.product.entity.PrdProductVersion;
import com.target.ydbank.product.enums.ChangeStatus;
import com.target.ydbank.product.enums.ChangeType;
import com.target.ydbank.product.enums.ProductStatus;
import com.target.ydbank.product.mapper.PrdFieldDefMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdProductVersionMapper;
import com.target.ydbank.product.support.ProductApprovalGateway;
import com.target.ydbank.product.support.ProductApprovalSynchronizer;
import com.target.ydbank.product.support.ProductAuditLogger;
import com.target.ydbank.product.support.ProductConstants;
import com.target.ydbank.product.support.ProductJsonSupport;
import com.target.ydbank.product.support.UserContextHolder;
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

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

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
 * 产品变更单元测试：版本号递增、已生效不可覆盖、关键要素存量影响确认、
 * 变更审批提交、强制变更通道与审批结果应用。
 */
@ExtendWith(MockitoExtension.class)
class ProductChangeServiceImplTest {

    private static final Long USER_ID = 1001L;

    private static final Long PRODUCT_ID = 9001L;

    private static final Long VERSION_ID = 9501L;

    private static final Long INSTANCE_ID = 88L;

    private static final String IDEMPOTENT_KEY = "idem-change-001";

    @Mock
    private PrdProductMapper prdProductMapper;

    @Mock
    private PrdProductExtMapper prdProductExtMapper;

    @Mock
    private PrdProductVersionMapper prdProductVersionMapper;

    @Mock
    private PrdFieldDefMapper prdFieldDefMapper;

    @Mock
    private ProductApprovalGateway productApprovalGateway;

    @Mock
    private ProductAuditLogger productAuditLogger;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ProductChangeServiceImpl productChangeService;

    @BeforeEach
    void setUp() {
        productChangeService = new ProductChangeServiceImpl(prdProductMapper, prdProductExtMapper,
                prdProductVersionMapper, prdFieldDefMapper, productApprovalGateway, productAuditLogger,
                redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        UserContextHolder.set(USER_ID);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("发起变更：版本号取最大值加一并快照变更前要素")
    void initiateIncrementsVersion() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ON_SHELF.name()));
        when(prdProductVersionMapper.selectMaxVersionNo(PRODUCT_ID)).thenReturn(2);
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(ext("execRate", "2.10000000")));

        ChangeInitiateDTO dto = new ChangeInitiateDTO();
        dto.setChangeReason("调整执行利率");
        dto.setEffectiveDate(LocalDate.now().plusDays(3));
        productChangeService.initiate(PRODUCT_ID, dto, IDEMPOTENT_KEY);

        ArgumentCaptor<PrdProductVersion> captor = ArgumentCaptor.forClass(PrdProductVersion.class);
        verify(prdProductVersionMapper).insert(captor.capture());
        PrdProductVersion saved = captor.getValue();
        assertEquals(3, saved.getVersionNo());
        assertEquals(ChangeType.CHANGE.name(), saved.getChangeType());
        assertEquals(ChangeStatus.DRAFT.name(), saved.getChangeStatus());
        assertTrue(ProductJsonSupport.read(saved.getBeforeValue()).containsKey("execRate"));
    }

    @Test
    @DisplayName("仅已上架或已下架产品可发起变更")
    void initiateRejectedForUnissuedProduct() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ISSUE_APPROVED.name()));

        BizException ex = assertThrows(BizException.class,
                () -> productChangeService.initiate(PRODUCT_ID, new ChangeInitiateDTO(), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_CHANGE_FORBIDDEN, ex.getErrorCode());
    }

    @Test
    @DisplayName("强制变更通道仅超级管理员可用")
    void initiateForceRejectedForNormalUser() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ON_SHELF.name()));
        ChangeInitiateDTO dto = new ChangeInitiateDTO();
        dto.setForce(true);

        BizException ex = assertThrows(BizException.class,
                () -> productChangeService.initiate(PRODUCT_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_CHANGE_FORCE_FORBIDDEN, ex.getErrorCode());
    }

    @Test
    @DisplayName("已生效版本不可覆盖")
    void saveItemsRejectedForEffectiveVersion() {
        when(prdProductVersionMapper.selectById(VERSION_ID))
                .thenReturn(version(ChangeStatus.EFFECTIVE.name(), ChangeType.CHANGE.name(),
                        values("execRate", "2.10000000"), values("execRate", "2.50000000")));
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ON_SHELF.name()));

        BizException ex = assertThrows(BizException.class,
                () -> productChangeService.saveItems(VERSION_ID, List.of(item("execRate", "2.6")),
                        IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_CHANGE_STATUS_CONFLICT, ex.getErrorCode());
    }

    @Test
    @DisplayName("变更项字段须在产品快照范围内")
    void saveItemsRejectedForUnknownField() {
        when(prdProductVersionMapper.selectById(VERSION_ID))
                .thenReturn(version(ChangeStatus.DRAFT.name(), ChangeType.CHANGE.name(),
                        values("execRate", "2.10000000"), ""));
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ON_SHELF.name()));
        when(prdFieldDefMapper.selectByTypeAndVersion(7101L, 1)).thenReturn(List.of(fieldDef("execRate")));

        BizException ex = assertThrows(BizException.class,
                () -> productChangeService.saveItems(VERSION_ID, List.of(item("unknownField", "1")),
                        IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_FIELD_NOT_IN_SNAPSHOT, ex.getErrorCode());
    }

    @Test
    @DisplayName("无变更项时不可提交")
    void submitRejectedWithoutChanges() {
        when(prdProductVersionMapper.selectById(VERSION_ID))
                .thenReturn(version(ChangeStatus.DRAFT.name(), ChangeType.CHANGE.name(),
                        values("execRate", "2.10000000"), values("execRate", "2.10000000")));
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ON_SHELF.name()));

        BizException ex = assertThrows(BizException.class,
                () -> productChangeService.submit(VERSION_ID, new ChangeSubmitDTO(), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_CHANGE_ITEMS_EMPTY, ex.getErrorCode());
    }

    @Test
    @DisplayName("关键要素变更须确认存量业务影响")
    void submitRejectedWithoutStockImpactConfirm() {
        when(prdProductVersionMapper.selectById(VERSION_ID))
                .thenReturn(version(ChangeStatus.DRAFT.name(), ChangeType.CHANGE.name(),
                        values("execRate", "2.10000000"), values("execRate", "2.50000000")));
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ON_SHELF.name()));

        BizException ex = assertThrows(BizException.class,
                () -> productChangeService.submit(VERSION_ID, new ChangeSubmitDTO(), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_CHANGE_STOCK_IMPACT_UNCONFIRMED, ex.getErrorCode());
        verify(productApprovalGateway, never()).submit(any(), any());
    }

    @Test
    @DisplayName("确认存量影响后提交变更审批：产品流转变更中并回写实例")
    void submitStartsApproval() {
        when(prdProductVersionMapper.selectById(VERSION_ID))
                .thenReturn(version(ChangeStatus.DRAFT.name(), ChangeType.CHANGE.name(),
                        values("execRate", "2.10000000"), values("execRate", "2.50000000")));
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ON_SHELF.name()));
        when(productApprovalGateway.hasEnabledFlow(ProductConstants.BIZ_TYPE_CHANGE)).thenReturn(true);
        when(prdProductMapper.casUpdateStatus(eq(PRODUCT_ID), eq(ProductStatus.ON_SHELF.name()),
                eq(ProductStatus.CHANGING.name()), any(), eq(USER_ID))).thenReturn(1);
        when(prdProductVersionMapper.casUpdateStatus(eq(VERSION_ID), eq(ChangeStatus.DRAFT.name()),
                eq(ChangeStatus.APPROVING.name()), any(), any(), eq(USER_ID))).thenReturn(1);
        ApprovalInstanceDTO instance = new ApprovalInstanceDTO();
        instance.setId(INSTANCE_ID);
        instance.setStatus(ProductApprovalSynchronizer.APPROVAL_APPROVING);
        when(productApprovalGateway.submit(any(ApprovalSubmitCommand.class), eq(IDEMPOTENT_KEY))).thenReturn(instance);
        when(prdProductVersionMapper.casUpdateStatus(eq(VERSION_ID), eq(ChangeStatus.APPROVING.name()),
                eq(ChangeStatus.APPROVING.name()), eq(INSTANCE_ID), any(), eq(USER_ID))).thenReturn(1);
        ChangeSubmitDTO dto = new ChangeSubmitDTO();
        dto.setConfirmStockImpact(true);

        productChangeService.submit(VERSION_ID, dto, IDEMPOTENT_KEY);

        // R-035：跨服务提交审批沿用本次提交的幂等键，不得传空
        verify(productApprovalGateway).submit(any(ApprovalSubmitCommand.class), eq(IDEMPOTENT_KEY));
        verify(prdProductMapper).casUpdateStatus(eq(PRODUCT_ID), eq(ProductStatus.ON_SHELF.name()),
                eq(ProductStatus.CHANGING.name()), any(), eq(USER_ID));
        verify(prdProductVersionMapper).casUpdateStatus(eq(VERSION_ID), eq(ChangeStatus.APPROVING.name()),
                eq(ChangeStatus.APPROVING.name()), eq(INSTANCE_ID), any(), eq(USER_ID));
    }

    @Test
    @DisplayName("强制变更由超级管理员提交后立即生效并告警审计")
    void forceSubmitAppliesImmediately() {
        UserContextHolder.setSuperAdmin(true);
        when(prdProductVersionMapper.selectById(VERSION_ID))
                .thenReturn(version(ChangeStatus.DRAFT.name(), ChangeType.FORCE.name(),
                        values("execRate", "2.10000000"), values("execRate", "2.50000000")));
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(ProductStatus.ON_SHELF.name()));
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(ext("execRate", "2.10000000")));
        when(prdProductMapper.updateById(any(PrdProduct.class))).thenReturn(1);
        when(prdFieldDefMapper.selectByTypeAndVersion(7101L, 1)).thenReturn(List.of(fieldDef("execRate")));
        when(prdProductExtMapper.updateValue(eq(PRODUCT_ID), eq("execRate"), eq("2.50000000"), eq(USER_ID)))
                .thenReturn(1);
        when(prdProductVersionMapper.casUpdateStatus(eq(VERSION_ID), eq(ChangeStatus.DRAFT.name()),
                eq(ChangeStatus.EFFECTIVE.name()), any(), any(), eq(USER_ID))).thenReturn(1);

        productChangeService.submit(VERSION_ID, new ChangeSubmitDTO(), IDEMPOTENT_KEY);

        verify(prdProductVersionMapper).casUpdateStatus(eq(VERSION_ID), eq(ChangeStatus.DRAFT.name()),
                eq(ChangeStatus.EFFECTIVE.name()), any(), any(), eq(USER_ID));
        verify(productAuditLogger).log(eq("CHANGE_FORCE"), eq(ProductAuditLogger.TARGET_VERSION),
                eq(String.valueOf(VERSION_ID)), eq("稳赢一号"), anyString(), anyString(), anyString());
        verify(productApprovalGateway, never()).submit(any(), any());
    }

    @Test
    @DisplayName("审批通过：应用新值、版本生效并回到已上架")
    void syncApprovalAppliesEffectiveVersion() {
        PrdProduct product = product(ProductStatus.CHANGING.name());
        when(prdProductVersionMapper.selectApproving(PRODUCT_ID))
                .thenReturn(version(ChangeStatus.APPROVING.name(), ChangeType.CHANGE.name(),
                        values("execRate", "2.10000000"), values("execRate", "2.50000000")));
        ApprovalInstanceDTO instance = new ApprovalInstanceDTO();
        instance.setStatus(ProductApprovalSynchronizer.APPROVAL_APPROVED);
        when(productApprovalGateway.getInstance(VERSION_ID, ProductConstants.BIZ_TYPE_CHANGE)).thenReturn(instance);
        when(prdProductMapper.updateById(any(PrdProduct.class))).thenReturn(1);
        when(prdFieldDefMapper.selectByTypeAndVersion(7101L, 1)).thenReturn(List.of(fieldDef("execRate")));
        when(prdProductExtMapper.updateValue(eq(PRODUCT_ID), eq("execRate"), eq("2.50000000"), eq(USER_ID)))
                .thenReturn(1);
        when(prdProductVersionMapper.casUpdateStatus(eq(VERSION_ID), eq(ChangeStatus.APPROVING.name()),
                eq(ChangeStatus.EFFECTIVE.name()), any(), any(), eq(USER_ID))).thenReturn(1);
        when(prdProductMapper.casUpdateStatus(eq(PRODUCT_ID), eq(ProductStatus.CHANGING.name()),
                eq(ProductStatus.ON_SHELF.name()), any(), eq(USER_ID))).thenReturn(1);

        ApprovalInstanceDTO result = productChangeService.syncApproval(product);

        assertEquals(instance, result);
        assertEquals(new BigDecimal("2.50000000"), product.getExecRate());
        assertEquals(ProductStatus.ON_SHELF.name(), product.getProdStatus());
    }

    @Test
    @DisplayName("审批拒绝：版本拒绝且产品回到已上架，不应用新值")
    void syncApprovalRejectsVersion() {
        PrdProduct product = product(ProductStatus.CHANGING.name());
        when(prdProductVersionMapper.selectApproving(PRODUCT_ID))
                .thenReturn(version(ChangeStatus.APPROVING.name(), ChangeType.CHANGE.name(),
                        values("execRate", "2.10000000"), values("execRate", "2.50000000")));
        ApprovalInstanceDTO instance = new ApprovalInstanceDTO();
        instance.setStatus(ProductApprovalSynchronizer.APPROVAL_REJECTED);
        when(productApprovalGateway.getInstance(VERSION_ID, ProductConstants.BIZ_TYPE_CHANGE)).thenReturn(instance);
        when(prdProductVersionMapper.casUpdateStatus(eq(VERSION_ID), eq(ChangeStatus.APPROVING.name()),
                eq(ChangeStatus.REJECTED.name()), any(), any(), eq(USER_ID))).thenReturn(1);
        when(prdProductMapper.casUpdateStatus(eq(PRODUCT_ID), eq(ProductStatus.CHANGING.name()),
                eq(ProductStatus.ON_SHELF.name()), any(), eq(USER_ID))).thenReturn(1);

        productChangeService.syncApproval(product);

        verify(prdProductMapper, never()).updateById(any(PrdProduct.class));
        assertEquals(ProductStatus.ON_SHELF.name(), product.getProdStatus());
    }

    private PrdProduct product(String prodStatus) {
        PrdProduct product = new PrdProduct();
        product.setId(PRODUCT_ID);
        product.setProdCode("P9001");
        product.setProdName("稳赢一号");
        product.setProdTypeId(7101L);
        product.setFieldVersion(1);
        product.setProdStatus(prodStatus);
        product.setOwnerUserId(USER_ID);
        product.setExecRate(new BigDecimal("2.10000000"));
        product.setMinAmount(new BigDecimal("10000.00"));
        product.setTermValue(12);
        product.setTermUnit("MONTH");
        return product;
    }

    private PrdProductVersion version(String status, String changeType, String before, String after) {
        PrdProductVersion version = new PrdProductVersion();
        version.setId(VERSION_ID);
        version.setProductId(PRODUCT_ID);
        version.setVersionNo(1);
        version.setChangeType(changeType);
        version.setChangeStatus(status);
        version.setBeforeValue(before);
        version.setAfterValue(after);
        version.setEffectiveDate(LocalDate.now().plusDays(1));
        return version;
    }

    private String values(String code, String value) {
        return ProductJsonSupport.write(Map.of(code, value));
    }

    private ChangeItemDTO item(String fieldCode, String fieldValue) {
        ChangeItemDTO item = new ChangeItemDTO();
        item.setFieldCode(fieldCode);
        item.setFieldValue(fieldValue);
        return item;
    }

    private PrdFieldDef fieldDef(String code) {
        PrdFieldDef def = new PrdFieldDef();
        def.setFieldCode(code);
        def.setFieldName("执行利率");
        def.setDataType("RATE");
        def.setStage("DECLARE");
        def.setDefVersion(1);
        def.setRequiredFlag(1);
        def.setStatus("ENABLED");
        return def;
    }

    private PrdProductExt ext(String code, String value) {
        PrdProductExt ext = new PrdProductExt();
        ext.setProductId(PRODUCT_ID);
        ext.setFieldCode(code);
        ext.setFieldValue(value);
        return ext;
    }
}
