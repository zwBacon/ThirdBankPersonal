package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.iam.core.contract.dto.ApprovalSubmitCommand;
import com.target.ydbank.product.dto.AttachmentGenerateDTO;
import com.target.ydbank.product.dto.AttachmentUploadDTO;
import com.target.ydbank.product.dto.GenBatchVO;
import com.target.ydbank.product.dto.IssueCompletenessVO;
import com.target.ydbank.product.dto.IssueSaveDTO;
import com.target.ydbank.product.dto.ProductFieldValueDTO;
import com.target.ydbank.product.dto.ProductSubmitResultVO;
import com.target.ydbank.product.entity.PrdAttachType;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.entity.PrdGenBatch;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductExt;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
import com.target.ydbank.product.mapper.PrdFieldDefMapper;
import com.target.ydbank.product.mapper.PrdGenBatchMapper;
import com.target.ydbank.product.mapper.PrdGenDetailMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.IssueCompletenessEngine;
import com.target.ydbank.product.support.ProductApprovalGateway;
import com.target.ydbank.product.support.ProductApprovalSynchronizer;
import com.target.ydbank.product.support.ProductFileGateway;
import com.target.ydbank.product.support.ProductFileRegistry;
import com.target.ydbank.product.support.UserContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 产品发行信息补充单元测试：R-025 完整性判定、R-026 完整性门禁、R-027 完整后锁定、
 * R-028 异步批次与续生成、发行审批提交前提。
 */
@ExtendWith(MockitoExtension.class)
class IssueInfoServiceImplTest {

    private static final Long USER_ID = 1001L;

    private static final Long PRODUCT_ID = 9001L;

    private static final Long TYPE_ID = 7101L;

    private static final Long ATTACH_TYPE_ID = 5001L;

    private static final String IDEMPOTENT_KEY = "idem-issue-001";

    @Mock
    private PrdProductMapper prdProductMapper;

    @Mock
    private PrdProductExtMapper prdProductExtMapper;

    @Mock
    private PrdTypeMapper prdTypeMapper;

    @Mock
    private PrdAttachTypeMapper prdAttachTypeMapper;

    @Mock
    private PrdFieldDefMapper prdFieldDefMapper;

    @Mock
    private PrdGenBatchMapper prdGenBatchMapper;

    @Mock
    private PrdGenDetailMapper prdGenDetailMapper;

    @Mock
    private ProductApprovalGateway productApprovalGateway;

    @Mock
    private ProductApprovalSynchronizer productApprovalSynchronizer;

    @Mock
    private ProductFileGateway productFileGateway;

    @Mock
    private ProductFileRegistry productFileRegistry;

    @Mock
    private ProductAttachmentGenerateWorker attachmentGenerateWorker;

    @Mock
    private TaskExecutor taskExecutor;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private IssueInfoServiceImpl issueInfoService;

    @BeforeEach
    void setUp() {
        issueInfoService = new IssueInfoServiceImpl(prdProductMapper, prdProductExtMapper, prdTypeMapper,
                prdAttachTypeMapper, prdFieldDefMapper, prdGenBatchMapper, prdGenDetailMapper,
                productApprovalGateway, productApprovalSynchronizer, productFileGateway, productFileRegistry,
                new IssueCompletenessEngine(), attachmentGenerateWorker, taskExecutor, redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        UserContextHolder.set(USER_ID);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("R-025：保存后即时判定完整性，完整时置位锁定标志")
    void saveShouldMarkIssueComplete() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(issueDefs());
        when(prdProductExtMapper.updateValue(any(), anyString(), anyString(), any())).thenReturn(0);
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(ext("issueStartDate", "2026-01-01")));
        when(prdProductMapper.casMarkIssueComplete(PRODUCT_ID, USER_ID)).thenReturn(1);

        IssueCompletenessVO result = issueInfoService.save(PRODUCT_ID,
                saveDTO("issueStartDate", "2026-01-01"), IDEMPOTENT_KEY);

        assertTrue(result.isComplete());
        verify(prdProductMapper).casMarkIssueComplete(PRODUCT_ID, USER_ID);
    }

    @Test
    @DisplayName("R-026：发行信息不完整时禁止生成附件")
    void generateShouldRejectIncompleteIssue() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(issueDefs());
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of());

        BizException exception = assertThrows(BizException.class,
                () -> issueInfoService.generateAllAttachments(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_ATTACHMENT_FORBIDDEN.getCode(), exception.getCode());
        verify(prdGenBatchMapper, never()).insert(any(PrdGenBatch.class));
    }

    @Test
    @DisplayName("R-026：发行信息不完整时禁止上传附件")
    void uploadShouldRejectIncompleteIssue() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(issueDefs());
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of());

        BizException exception = assertThrows(BizException.class,
                () -> issueInfoService.uploadAttachment(PRODUCT_ID, uploadDTO(), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_ATTACHMENT_FORBIDDEN.getCode(), exception.getCode());
        verify(productFileGateway, never()).registerAttachmentFile(any(), any(), anyString());
    }

    @Test
    @DisplayName("单附件生成：完整后同步执行并回写明细")
    void generateSingleAttachmentShouldRunWorker() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(issueDefs());
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(ext("issueStartDate", "2026-01-01")));
        when(prdAttachTypeMapper.selectList(any())).thenReturn(List.of(attachType()));
        when(prdGenBatchMapper.selectById(any())).thenReturn(batch("SUCCESS"));
        when(prdGenDetailMapper.selectByBatch(any())).thenReturn(List.of());

        AttachmentGenerateDTO dto = new AttachmentGenerateDTO();
        dto.setAttachCode("PROSPECTUS");
        GenBatchVO result = issueInfoService.generateAttachment(PRODUCT_ID, dto, IDEMPOTENT_KEY);

        assertNotNull(result.getId());
        verify(prdGenBatchMapper).insert(any(PrdGenBatch.class));
        verify(attachmentGenerateWorker).process(anyLong());
    }

    @Test
    @DisplayName("R-028：一键生成异步执行并返回待执行批次")
    void generateAllShouldDispatchAsyncBatch() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(issueDefs());
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(ext("issueStartDate", "2026-01-01")));
        when(prdAttachTypeMapper.selectList(any())).thenReturn(List.of(attachType()));
        when(prdGenDetailMapper.selectByBatch(any())).thenReturn(List.of());

        GenBatchVO result = issueInfoService.generateAllAttachments(PRODUCT_ID, IDEMPOTENT_KEY);

        assertEquals("PENDING", result.getStatus());
        assertEquals(1, result.getTotalCount().intValue());
        verify(taskExecutor).execute(any(Runnable.class));
        verify(attachmentGenerateWorker, never()).process(anyLong());
    }

    @Test
    @DisplayName("R-028：部分成功批次可续生成，失败明细复位后异步重跑")
    void retryShouldResetFailedDetails() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        when(prdGenBatchMapper.selectById(7001L)).thenReturn(batch("PARTIAL"));
        when(prdGenDetailMapper.resetFailedByBatch(eq(7001L), eq(USER_ID))).thenReturn(1);
        when(prdGenBatchMapper.updateById(any(PrdGenBatch.class))).thenReturn(1);
        when(prdGenDetailMapper.selectByBatch(7001L)).thenReturn(List.of());

        GenBatchVO result = issueInfoService.retryBatch(PRODUCT_ID, 7001L, IDEMPOTENT_KEY);

        assertEquals("PENDING", result.getStatus());
        verify(taskExecutor).execute(any(Runnable.class));
    }

    @Test
    @DisplayName("R-028：全部成功的批次不可续生成")
    void retryShouldRejectSuccessfulBatch() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        when(prdGenBatchMapper.selectById(7001L)).thenReturn(batch("SUCCESS"));

        BizException exception = assertThrows(BizException.class,
                () -> issueInfoService.retryBatch(PRODUCT_ID, 7001L, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_GEN_BATCH_RETRY_FORBIDDEN.getCode(), exception.getCode());
        verify(prdGenDetailMapper, never()).resetFailedByBatch(any(), any());
    }

    @Test
    @DisplayName("提交发行审批：信息不完整即拒绝")
    void submitShouldRejectIncompleteIssue() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(issueDefs());
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of());

        BizException exception = assertThrows(BizException.class,
                () -> issueInfoService.submit(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_ISSUE_INCOMPLETE.getCode(), exception.getCode());
        verify(productApprovalGateway, never()).submit(any(), anyString());
    }

    @Test
    @DisplayName("提交发行审批：必需附件缺失即拒绝（R-026）")
    void submitShouldRejectMissingRequiredAttachment() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(issueDefs());
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(ext("issueStartDate", "2026-01-01")));
        when(prdAttachTypeMapper.selectList(any())).thenReturn(List.of(attachType()));
        when(prdGenDetailMapper.selectSuccessByProduct(PRODUCT_ID)).thenReturn(List.of());

        BizException exception = assertThrows(BizException.class,
                () -> issueInfoService.submit(PRODUCT_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_ATTACHMENT_REQUIRED_MISSING.getCode(), exception.getCode());
        verify(productApprovalGateway, never()).submit(any(), anyString());
    }

    @Test
    @DisplayName("提交发行审批：信息与必需附件齐备后进入发行待审")
    void submitShouldEnterIssuePending() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product());
        when(prdFieldDefMapper.selectByTypeAndVersion(TYPE_ID, 1)).thenReturn(issueDefs());
        when(prdProductExtMapper.selectByProduct(PRODUCT_ID)).thenReturn(List.of(ext("issueStartDate", "2026-01-01")));
        when(prdAttachTypeMapper.selectList(any())).thenReturn(List.of());
        when(productFileGateway.generateIssueApprovalFile(anyString(), anyString(), eq(PRODUCT_ID), eq("P001")))
                .thenReturn(9901L);
        when(prdProductMapper.casUpdateStatus(eq(PRODUCT_ID), eq("ISSUE_FILLING"), eq("ISSUE_PENDING"), any(), any()))
                .thenReturn(1);
        when(productApprovalGateway.submit(any(), eq(IDEMPOTENT_KEY))).thenReturn(instance());

        ProductSubmitResultVO result = issueInfoService.submit(PRODUCT_ID, IDEMPOTENT_KEY);

        assertEquals("ISSUE_PENDING", result.getProdStatus());
        assertEquals(9901L, result.getApprovalFileId());
        ArgumentCaptor<ApprovalSubmitCommand> commandCaptor = ArgumentCaptor.forClass(ApprovalSubmitCommand.class);
        verify(productApprovalGateway).submit(commandCaptor.capture(), eq(IDEMPOTENT_KEY));
        assertEquals("PRODUCT_ISSUE", commandCaptor.getValue().getBizType());
        assertEquals(String.valueOf(PRODUCT_ID), commandCaptor.getValue().getBizId());
    }

    private PrdProduct product() {
        PrdProduct product = new PrdProduct();
        product.setId(PRODUCT_ID);
        product.setProdCode("P001");
        product.setProdName("活期宝");
        product.setProdTypeId(TYPE_ID);
        product.setProdTypeCode("CURRENT_DEPOSIT");
        product.setCurrency("CNY");
        product.setProdStatus("ISSUE_FILLING");
        product.setFieldVersion(1);
        product.setIssueCompleteFlag(1);
        product.setShelfStatus("OFF_SHELF");
        product.setOwnerUserId(USER_ID);
        product.setVersion(0);
        product.setDelFlag(0);
        return product;
    }

    private List<PrdFieldDef> issueDefs() {
        PrdFieldDef def = new PrdFieldDef();
        def.setProdTypeId(TYPE_ID);
        def.setDefVersion(1);
        def.setFieldCode("issueStartDate");
        def.setFieldName("发行起始日");
        def.setDataType("DATE");
        def.setStage("ISSUE");
        def.setGroupName("发行日期信息");
        def.setRequiredFlag(1);
        def.setSortNo(10);
        def.setStatus("ENABLED");
        def.setVersion(0);
        def.setDelFlag(0);
        return List.of(def);
    }

    private PrdProductExt ext(String fieldCode, String fieldValue) {
        PrdProductExt ext = new PrdProductExt();
        ext.setProductId(PRODUCT_ID);
        ext.setFieldCode(fieldCode);
        ext.setFieldValue(fieldValue);
        ext.setStage("ISSUE");
        ext.setFieldVersion(1);
        ext.setGroupName("发行日期信息");
        ext.setSortNo(10);
        return ext;
    }

    private PrdAttachType attachType() {
        PrdAttachType type = new PrdAttachType();
        type.setId(ATTACH_TYPE_ID);
        type.setProdTypeId(TYPE_ID);
        type.setAttachCode("PROSPECTUS");
        type.setAttachName("产品说明书");
        type.setRequiredFlag(1);
        type.setGenerableFlag(1);
        type.setSortNo(10);
        type.setStatus("ENABLED");
        type.setVersion(0);
        type.setDelFlag(0);
        return type;
    }

    private PrdGenBatch batch(String status) {
        PrdGenBatch batch = new PrdGenBatch();
        batch.setId(7001L);
        batch.setBatchNo("PB7001");
        batch.setBizType("PRODUCT_ATTACHMENT");
        batch.setProductId(PRODUCT_ID);
        batch.setGenType("ATTACHMENT");
        batch.setTotalCount(1);
        batch.setSuccessCount(0);
        batch.setFailCount(0);
        batch.setStatus(status);
        batch.setVersion(0);
        batch.setDelFlag(0);
        return batch;
    }

    private IssueSaveDTO saveDTO(String fieldCode, String fieldValue) {
        ProductFieldValueDTO field = new ProductFieldValueDTO();
        field.setFieldCode(fieldCode);
        field.setFieldValue(fieldValue);
        IssueSaveDTO dto = new IssueSaveDTO();
        dto.setFields(List.of(field));
        return dto;
    }

    private AttachmentUploadDTO uploadDTO() {
        AttachmentUploadDTO dto = new AttachmentUploadDTO();
        dto.setAttachCode("PROSPECTUS");
        dto.setFileName("产品说明书.pdf");
        dto.setStorageBucket("ydbank-product");
        dto.setStoragePath("product/9001/prospectus.pdf");
        dto.setSizeBytes(1024L);
        dto.setMimeType("application/pdf");
        return dto;
    }

    private ApprovalInstanceDTO instance() {
        ApprovalInstanceDTO dto = new ApprovalInstanceDTO();
        dto.setId(7801L);
        dto.setInstanceNo("AP7801");
        dto.setStatus("APPROVING");
        return dto;
    }
}
