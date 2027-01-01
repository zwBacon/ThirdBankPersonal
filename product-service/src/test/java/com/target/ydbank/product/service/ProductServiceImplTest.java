package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.product.convert.ProductConvert;
import com.target.ydbank.product.dto.ProductDetailVO;
import com.target.ydbank.product.dto.ProductFieldValueDTO;
import com.target.ydbank.product.dto.ProductQueryDTO;
import com.target.ydbank.product.dto.ProductSaveDTO;
import com.target.ydbank.product.dto.ProductSubmitResultVO;
import com.target.ydbank.product.dto.ProductVO;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductExt;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.mapper.PrdCatalogMapper;
import com.target.ydbank.product.mapper.PrdFieldDefMapper;
import com.target.ydbank.product.mapper.PrdProductChannelMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.ProductApprovalGateway;
import com.target.ydbank.product.support.ProductApprovalSynchronizer;
import com.target.ydbank.product.support.ProductCodeGenerator;
import com.target.ydbank.product.support.ProductConstants;
import com.target.ydbank.product.support.ProductFileGateway;
import com.target.ydbank.product.support.ProductFileRegistry;
import com.target.ydbank.product.support.UserContextHolder;
import org.junit.jupiter.api.AfterEach;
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

import java.math.BigDecimal;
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
 * 产品台账与申报单元测试：R-023 代码锁与不释放、R-024 版本快照、R-035 幂等、
 * 提交必填校验、无模板落待审批、审批拒绝回草稿与台账动作。
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    private static final Long USER_ID = 1001L;

    private static final Long TYPE_ID = 7101L;

    private static final Long PRODUCT_ID = 9001L;

    private static final String IDEMPOTENT_KEY = "idem-product-001";

    @Mock
    private PrdProductMapper prdProductMapper;

    @Mock
    private PrdProductExtMapper prdProductExtMapper;

    @Mock
    private PrdProductChannelMapper prdProductChannelMapper;

    @Mock
    private PrdTypeMapper prdTypeMapper;

    @Mock
    private PrdFieldDefMapper prdFieldDefMapper;

    @Mock
    private PrdCatalogMapper prdCatalogMapper;

    @Mock
    private ProductApprovalGateway productApprovalGateway;

    @Mock
    private ProductApprovalSynchronizer productApprovalSynchronizer;

    @Mock
    private ProductCodeGenerator productCodeGenerator;

    @Mock
    private ProductFileGateway productFileGateway;

    @Mock
    private ProductFileRegistry productFileRegistry;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private final ProductConvert productConvert = Mappers.getMapper(ProductConvert.class);

    private ProductServiceImpl productService;

    @BeforeEach
    void setUp() {
        productService = new ProductServiceImpl(prdProductMapper, prdProductExtMapper, prdProductChannelMapper,
                prdTypeMapper, prdFieldDefMapper, prdCatalogMapper, productConvert, productApprovalGateway,
                productApprovalSynchronizer, productCodeGenerator, productFileGateway, productFileRegistry,
                redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        lenient().when(productCodeGenerator.next(anyString())).thenReturn("PDCD202612310001");
        UserContextHolder.set(USER_ID);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("R-023：新增草稿固化字段定义版本，扩展要素带分组与版本快照")
    void createDraftShouldSnapshotFieldVersion() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(3));
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 3)).thenReturn(
                List.of(fieldDef("prodName", "产品名称", "STRING", 1, 3),
                        fieldDef("minAmount", "起存金额", "AMOUNT", 1, 3)));
        when(prdProductExtMapper.updateValue(any(), anyString(), anyString(), any())).thenReturn(0);

        Long productId = productService.createDraft(saveDTO(fieldValue("minAmount", "1000.00")),
                IDEMPOTENT_KEY);

        ArgumentCaptor<PrdProduct> productCaptor = ArgumentCaptor.forClass(PrdProduct.class);
        verify(prdProductMapper).insert(productCaptor.capture());
        assertEquals(productId, productCaptor.getValue().getId());
        assertEquals("PDCD202612310001", productCaptor.getValue().getProdCode());
        assertEquals(3, productCaptor.getValue().getFieldVersion().intValue());
        assertEquals("CURRENT_DEPOSIT", productCaptor.getValue().getProdTypeCode());
        assertEquals("DRAFT", productCaptor.getValue().getProdStatus());
        assertEquals(USER_ID, productCaptor.getValue().getOwnerUserId());
        assertEquals(new BigDecimal("1000.00"), productCaptor.getValue().getMinAmount());

        ArgumentCaptor<PrdProductExt> extCaptor = ArgumentCaptor.forClass(PrdProductExt.class);
        verify(prdProductExtMapper).insert(extCaptor.capture());
        assertEquals("minAmount", extCaptor.getValue().getFieldCode());
        assertEquals(3, extCaptor.getValue().getFieldVersion().intValue());
        assertEquals("期限与起点", extCaptor.getValue().getGroupName());
    }

    @Test
    @DisplayName("R-023：产品代码由系统生成，历史占用同号时重取")
    void createDraftShouldAllocateUnusedProdCode() {
        when(prdTypeMapper.selectById(TYPE_ID)).thenReturn(prodType(1));
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(List.of());
        when(productCodeGenerator.next("CURRENT_DEPOSIT")).thenReturn("PDCD202612310001", "PDCD202612310002");
        when(prdProductMapper.countByProdCode("PDCD202612310001")).thenReturn(1L);
        when(prdProductMapper.countByProdCode("PDCD202612310002")).thenReturn(0L);

        productService.createDraft(saveDTO(null), IDEMPOTENT_KEY);

        ArgumentCaptor<PrdProduct> productCaptor = ArgumentCaptor.forClass(PrdProduct.class);
        verify(prdProductMapper).insert(productCaptor.capture());
        assertEquals("PDCD202612310002", productCaptor.getValue().getProdCode());
    }

    @Test
    @DisplayName("R-023：提交后产品锁定，不可再修改")
    void updateDraftShouldRejectSubmittedProduct() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product("DECLARE_PENDING"));

        BizException exception = assertThrows(BizException.class,
                () -> productService.updateDraft(PRODUCT_ID, saveDTO(null), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_NOT_EDITABLE.getCode(), exception.getCode());
        verify(prdProductMapper, never()).updateById(any(PrdProduct.class));
    }

    @Test
    @DisplayName("R-027：发行信息完整后申报基础信息锁定")
    void updateDraftShouldRejectLockedBaseInfo() {
        PrdProduct locked = product("ISSUE_FILLING");
        locked.setIssueCompleteFlag(1);
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(locked);

        BizException exception = assertThrows(BizException.class,
                () -> productService.updateDraft(PRODUCT_ID, saveDTO(null), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_ISSUE_LOCKED.getCode(), exception.getCode());
        verify(prdProductMapper, never()).updateById(any(PrdProduct.class));
    }

    @Test
    @DisplayName("R-035：重复幂等键即拒绝写操作")
    void createDraftShouldRejectDuplicatedIdempotentKey() {
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        BizException exception = assertThrows(BizException.class,
                () -> productService.createDraft(saveDTO(null), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.IDEMPOTENT_CONFLICT.getCode(), exception.getCode());
        verify(prdProductMapper, never()).insert(any(PrdProduct.class));
    }

    @Test
    @DisplayName("提交：必填字段缺失即拒绝，不生成审批单也不提交审批")
    void submitShouldRejectMissingRequiredFields() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product("DRAFT"));
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1))
                .thenReturn(List.of(fieldDef("minAmount", "起存金额", "AMOUNT", 1)));
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of());

        BizException exception = assertThrows(BizException.class,
                () -> productService.submit(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_FIELD_REQUIRED.getCode(), exception.getCode());
        verify(productFileGateway, never()).generateDeclareFile(anyString(), anyString(), any(), anyString());
        verify(productApprovalGateway, never()).submit(any(), anyString());
    }

    @Test
    @DisplayName("提交：有可用模板时状态置申报待审并生成审批单文件")
    void submitShouldEnterDeclarePending() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product("DRAFT"));
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1))
                .thenReturn(List.of(fieldDef("minAmount", "起存金额", "AMOUNT", 1)));
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID))
                .thenReturn(List.of(ext("minAmount", "1000.00")));
        when(productFileGateway.generateDeclareFile(anyString(), anyString(), eq(PRODUCT_ID), eq("P001")))
                .thenReturn(8801L);
        when(prdProductMapper.casUpdateStatus(eq(PRODUCT_ID), eq("DRAFT"), eq("DECLARE_PENDING"), any(), any()))
                .thenReturn(1);
        when(productApprovalGateway.submit(any(), eq(IDEMPOTENT_KEY)))
                .thenReturn(instance(7701L, "AP7701", "APPROVING"));

        ProductSubmitResultVO result = productService.submit(PRODUCT_ID, IDEMPOTENT_KEY);

        assertEquals("DECLARE_PENDING", result.getProdStatus());
        assertEquals(8801L, result.getApprovalFileId());
        assertEquals("APPROVING", result.getApprovalStatus());
        assertEquals(7701L, result.getInstanceId());
    }

    @Test
    @DisplayName("提交：无可用模板时产品落待审批，可在台账手动提交（附录 B.1）")
    void submitShouldFallbackToPendingApproval() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product("DRAFT"));
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1))
                .thenReturn(List.of(fieldDef("minAmount", "起存金额", "AMOUNT", 1)));
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID))
                .thenReturn(List.of(ext("minAmount", "1000.00")));
        when(productFileGateway.generateDeclareFile(anyString(), anyString(), any(), anyString())).thenReturn(8801L);
        when(prdProductMapper.casUpdateStatus(eq(PRODUCT_ID), eq("DRAFT"), eq("DECLARE_PENDING"), any(), any()))
                .thenReturn(1);
        when(prdProductMapper.casUpdateStatus(eq(PRODUCT_ID), eq("DECLARE_PENDING"), eq("PENDING_APPROVAL"),
                any(), any())).thenReturn(1);
        when(productApprovalGateway.submit(any(), anyString()))
                .thenReturn(instance(7702L, "AP7702", "PENDING_SUBMIT"));

        ProductSubmitResultVO result = productService.submit(PRODUCT_ID, IDEMPOTENT_KEY);

        assertEquals("PENDING_APPROVAL", result.getProdStatus());
        verify(prdProductMapper).casUpdateStatus(PRODUCT_ID, "DECLARE_PENDING", "PENDING_APPROVAL", null, USER_ID);
    }

    @Test
    @DisplayName("台账手动提交：无可用模板即拒绝")
    void manualSubmitShouldRequireEnabledFlow() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product("PENDING_APPROVAL"));
        when(productApprovalGateway.hasEnabledFlow()).thenReturn(false);

        BizException exception = assertThrows(BizException.class,
                () -> productService.manualSubmit(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_APPROVAL_TEMPLATE_UNAVAILABLE.getCode(), exception.getCode());
        verify(productApprovalGateway, never()).manualSubmit(any(), anyString());
    }

    @Test
    @DisplayName("台账手动提交：模板可用时重新发起并回到申报待审")
    void manualSubmitShouldResumeApproval() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product("PENDING_APPROVAL"));
        when(productApprovalGateway.hasEnabledFlow()).thenReturn(true);
        when(productApprovalGateway.getInstance(PRODUCT_ID, ProductConstants.BIZ_TYPE_DECLARE))
                .thenReturn(instance(7702L, "AP7702", "PENDING_SUBMIT"));
        when(prdProductMapper.casUpdateStatus(eq(PRODUCT_ID), eq("PENDING_APPROVAL"), eq("DECLARE_PENDING"),
                any(), any())).thenReturn(1);

        ProductSubmitResultVO result = productService.manualSubmit(PRODUCT_ID, IDEMPOTENT_KEY);

        assertEquals("DECLARE_PENDING", result.getProdStatus());
        verify(productApprovalGateway).manualSubmit(7702L, IDEMPOTENT_KEY);
    }

    @Test
    @DisplayName("审批结果同步：详情返回同步后的产品状态与审批实例")
    void detailShouldExposeSynchronizedApprovalInfo() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product("DECLARE_PENDING"));
        when(productApprovalSynchronizer.sync(any(PrdProduct.class))).thenAnswer(invocation -> {
            PrdProduct target = invocation.getArgument(0);
            target.setProdStatus("DRAFT");
            return instance(7703L, "AP7703", "REJECTED");
        });
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(List.of());
        when(prdProductChannelMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of());
        when(prdTypeMapper.selectBatchIds(any())).thenReturn(List.of());

        ProductDetailVO detail = productService.detail(PRODUCT_ID);

        assertEquals("DRAFT", detail.getProduct().getProdStatus());
        assertEquals("AP7703", detail.getProduct().getApprovalInstanceNo());
        assertEquals("REJECTED", detail.getProduct().getApprovalStatus());
    }

    @Test
    @DisplayName("台账动作：待审批且有模板时出现提交审批，否则不出现")
    void pageShouldResolveSubmitApprovalAction() {
        when(prdProductMapper.selectPage(any(), any())).thenAnswer(invocation -> {
            Page<PrdProduct> page = invocation.getArgument(0);
            page.setRecords(List.of(product("PENDING_APPROVAL")));
            return page;
        });
        when(prdTypeMapper.selectBatchIds(any())).thenReturn(List.of(prodType(1)));
        when(productApprovalGateway.hasEnabledFlow()).thenReturn(true);

        ProductQueryDTO query = new ProductQueryDTO();
        Page<ProductVO> page = productService.page(query);
        assertTrue(page.getRecords().get(0).getActions().contains("SUBMIT_APPROVAL"));

        when(productApprovalGateway.hasEnabledFlow()).thenReturn(false);
        Page<ProductVO> withoutTemplate = productService.page(query);
        assertFalse(withoutTemplate.getRecords().get(0).getActions().contains("SUBMIT_APPROVAL"));
    }

    @Test
    @DisplayName("台账动作：草稿可续写，申报待审仅可进入文件管理")
    void pageShouldResolveActionsByStatus() {
        when(prdProductMapper.selectPage(any(), any())).thenAnswer(invocation -> {
            Page<PrdProduct> page = invocation.getArgument(0);
            page.setRecords(List.of(product("DECLARE_PENDING")));
            return page;
        });
        when(prdTypeMapper.selectBatchIds(any())).thenReturn(List.of(prodType(1)));

        ProductVO vo = productService.page(new ProductQueryDTO()).getRecords().get(0);

        assertTrue(vo.getActions().contains("FILE_MANAGE"));
        assertFalse(vo.getActions().contains("EDIT"));
        assertFalse(vo.getActions().contains("SUBMIT_APPROVAL"));
    }

    private PrdType prodType(int fieldVersion) {
        PrdType type = new PrdType();
        type.setId(TYPE_ID);
        type.setProdTypeCode("CURRENT_DEPOSIT");
        type.setProdTypeName("活期存款");
        type.setCategory("DEPOSIT");
        type.setFieldVersion(fieldVersion);
        type.setStatus("ENABLED");
        type.setVersion(0);
        type.setDelFlag(0);
        return type;
    }

    private PrdFieldDef fieldDef(String fieldCode, String fieldName, String dataType, int requiredFlag) {
        return fieldDef(fieldCode, fieldName, dataType, requiredFlag, 1);
    }

    private PrdFieldDef fieldDef(String fieldCode, String fieldName, String dataType, int requiredFlag,
                                 int defVersion) {
        PrdFieldDef def = new PrdFieldDef();
        def.setProdTypeId(TYPE_ID);
        def.setDefVersion(defVersion);
        def.setFieldCode(fieldCode);
        def.setFieldName(fieldName);
        def.setDataType(dataType);
        def.setStage("DECLARE");
        def.setGroupName("prodName".equals(fieldCode) ? "基础信息" : "期限与起点");
        def.setRequiredFlag(requiredFlag);
        def.setSortNo(10);
        def.setStatus("ENABLED");
        def.setVersion(0);
        def.setDelFlag(0);
        return def;
    }

    private PrdProduct product(String prodStatus) {
        PrdProduct product = new PrdProduct();
        product.setId(PRODUCT_ID);
        product.setProdCode("P001");
        product.setProdName("活期宝");
        product.setProdTypeId(TYPE_ID);
        product.setProdTypeCode("CURRENT_DEPOSIT");
        product.setCurrency("CNY");
        product.setProdStatus(prodStatus);
        product.setFieldVersion(1);
        product.setIssueCompleteFlag(0);
        product.setShelfStatus("OFF_SHELF");
        product.setOwnerUserId(USER_ID);
        product.setVersion(0);
        product.setDelFlag(0);
        return product;
    }

    private PrdProductExt ext(String fieldCode, String fieldValue) {
        PrdProductExt ext = new PrdProductExt();
        ext.setProductId(PRODUCT_ID);
        ext.setFieldCode(fieldCode);
        ext.setFieldValue(fieldValue);
        ext.setStage("DECLARE");
        ext.setFieldVersion(1);
        ext.setGroupName("期限与起点");
        ext.setSortNo(10);
        return ext;
    }

    private ProductSaveDTO saveDTO(ProductFieldValueDTO field) {
        ProductSaveDTO dto = new ProductSaveDTO();
        dto.setProdTypeId(TYPE_ID);
        dto.setProdName("活期宝");
        dto.setFields(field == null ? List.of() : List.of(field));
        return dto;
    }

    private ProductFieldValueDTO fieldValue(String fieldCode, String value) {
        ProductFieldValueDTO dto = new ProductFieldValueDTO();
        dto.setFieldCode(fieldCode);
        dto.setFieldValue(value);
        return dto;
    }

    private ApprovalInstanceDTO instance(Long id, String instanceNo, String status) {
        ApprovalInstanceDTO dto = new ApprovalInstanceDTO();
        dto.setId(id);
        dto.setInstanceNo(instanceNo);
        dto.setStatus(status);
        return dto;
    }
}
