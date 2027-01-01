package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.dto.IssueCompletenessVO;
import com.target.ydbank.product.dto.ProductFileCatalogItemVO;
import com.target.ydbank.product.dto.ProductFileCatalogVO;
import com.target.ydbank.product.dto.ProductFileQueryDTO;
import com.target.ydbank.product.entity.PrdAttachType;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductFile;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
import com.target.ydbank.product.mapper.PrdGenDetailMapper;
import com.target.ydbank.product.mapper.PrdProductFileMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.support.ProductFileGateway;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 产品文件管理单元测试：R-032 被审批引用不可删除、同名文件生成新版本，
 * R-026 附件生成门禁，文件清单含未生成行，数据范围过滤与附件重新生成委派。
 */
@ExtendWith(MockitoExtension.class)
class ProductFileServiceImplTest {

    private static final Long USER_ID = 1001L;

    private static final Long PRODUCT_ID = 9001L;

    private static final Long TYPE_ID = 7101L;

    private static final Long FILE_RECORD_ID = 7001L;

    private static final String IDEMPOTENT_KEY = "idem-file-001";

    private static final String ATTACH_FILE_CODE = "PRODUCT_ATTACHMENT_9001_PROSPECTUS";

    @Mock
    private PrdProductMapper prdProductMapper;

    @Mock
    private PrdProductFileMapper prdProductFileMapper;

    @Mock
    private PrdGenDetailMapper prdGenDetailMapper;

    @Mock
    private PrdAttachTypeMapper prdAttachTypeMapper;

    @Mock
    private ProductFileGateway productFileGateway;

    @Mock
    private IssueInfoService issueInfoService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ProductFileServiceImpl productFileService;

    @BeforeEach
    void setUp() {
        productFileService = new ProductFileServiceImpl(prdProductMapper, prdProductFileMapper, prdGenDetailMapper,
                prdAttachTypeMapper, productFileGateway, issueInfoService, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        UserContextHolder.set(USER_ID);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("R-032：被审批引用的文件不可删除")
    void deleteShouldRejectReferencedFile() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(USER_ID));
        when(prdProductFileMapper.selectById(FILE_RECORD_ID)).thenReturn(file("ATTACHMENT", 1));

        BizException exception = assertThrows(BizException.class,
                () -> productFileService.delete(PRODUCT_ID, FILE_RECORD_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_FILE_DELETE_FORBIDDEN.getCode(), exception.getCode());
        verify(prdProductFileMapper, never()).logicDeleteById(anyLong(), any());
    }

    @Test
    @DisplayName("删除文件：未引用文件逻辑删除并同步失效生成明细")
    void deleteShouldLogicDeleteFile() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(USER_ID));
        when(prdProductFileMapper.selectById(FILE_RECORD_ID)).thenReturn(file("ATTACHMENT", 0));

        productFileService.delete(PRODUCT_ID, FILE_RECORD_ID, IDEMPOTENT_KEY);

        verify(prdProductFileMapper).logicDeleteById(FILE_RECORD_ID, USER_ID);
        verify(prdGenDetailMapper).logicDeleteByFileId(PRODUCT_ID, 8801L, USER_ID);
    }

    @Test
    @DisplayName("重新生成：审批单不支持重新生成")
    void regenerateShouldRejectApprovalFile() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(USER_ID));
        when(prdProductFileMapper.selectById(FILE_RECORD_ID)).thenReturn(file("APPROVAL", 0));

        BizException exception = assertThrows(BizException.class,
                () -> productFileService.regenerate(PRODUCT_ID, FILE_RECORD_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PRODUCT_FILE_REGENERATE_FORBIDDEN.getCode(), exception.getCode());
        verify(issueInfoService, never()).generateAttachment(any(), any(), anyString());
    }

    @Test
    @DisplayName("R-032：附件重新生成后返回新版本文件")
    void regenerateShouldReturnNewVersion() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(USER_ID));
        when(prdProductFileMapper.selectById(FILE_RECORD_ID)).thenReturn(file("ATTACHMENT", 0));
        PrdProductFile newVersion = file("ATTACHMENT", 0);
        newVersion.setVersionNo(2);
        newVersion.setFileId(9911L);
        when(prdProductFileMapper.selectList(any())).thenReturn(List.of(newVersion));

        Long fileId = productFileService.regenerate(PRODUCT_ID, FILE_RECORD_ID, IDEMPOTENT_KEY);

        assertEquals(9911L, fileId);
        verify(issueInfoService).generateAttachment(any(), any(), anyString());
    }

    @Test
    @DisplayName("数据范围：非本人产品按不存在处理")
    void pageShouldRejectOutOfScopeProduct() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(2002L));

        BizException exception = assertThrows(BizException.class,
                () -> productFileService.page(query()));

        assertEquals(ErrorCode.PRODUCT_NOT_FOUND.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("一键生成：委派发行信息补充的异步批次（R-028）")
    void generateAllShouldDelegate() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(USER_ID));

        productFileService.generateAll(PRODUCT_ID, IDEMPOTENT_KEY);

        verify(issueInfoService).generateAllAttachments(PRODUCT_ID, IDEMPOTENT_KEY);
    }

    @Test
    @DisplayName("文件清单：列示未生成的附件行，发行信息不完整时禁止生成与上传（R-026）")
    void catalogShouldListUngeneratedAttachmentsWithIssueGate() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(USER_ID));
        when(issueInfoService.completeness(PRODUCT_ID)).thenReturn(completeness(false));
        when(prdProductFileMapper.selectList(any())).thenReturn(List.of());
        when(prdAttachTypeMapper.selectList(any())).thenReturn(List.of(attachType("PROSPECTUS", "产品说明书", 1)));

        ProductFileCatalogVO catalog = productFileService.catalog(PRODUCT_ID);

        assertEquals(0, catalog.getIssueCompleteFlag().intValue());
        assertEquals(3, catalog.getItems().size());
        ProductFileCatalogItemVO declareApproval = catalog.getItems().get(0);
        assertEquals("APPROVAL", declareApproval.getFileType());
        assertEquals("NOT_GENERATED", declareApproval.getStatus());
        assertFalse(declareApproval.isCanPreview());
        ProductFileCatalogItemVO attachment = catalog.getItems().get(2);
        assertEquals("ATTACHMENT", attachment.getFileType());
        assertEquals("NOT_GENERATED", attachment.getStatus());
        assertEquals(0, attachment.getVersionNo().intValue());
        assertEquals(0, attachment.getVersionCount().intValue());
        assertFalse(attachment.isCanGenerate());
        assertFalse(attachment.isCanUpload());
        assertEquals("发行信息补充完整后方可生成或上传附件", attachment.getBlockedReason());
    }

    @Test
    @DisplayName("文件清单：已生成附件回显版本，被审批引用的文件不可删除（R-032）")
    void catalogShouldExposeVersionAndReferenceProtection() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(USER_ID));
        when(issueInfoService.completeness(PRODUCT_ID)).thenReturn(completeness(true));
        PrdProductFile history = file("ATTACHMENT", 0);
        history.setStatus("HISTORY");
        history.setVersionNo(1);
        PrdProductFile enabled = file("ATTACHMENT", 1);
        enabled.setVersionNo(2);
        when(prdProductFileMapper.selectList(any())).thenReturn(List.of(enabled, history));
        when(prdAttachTypeMapper.selectList(any())).thenReturn(List.of(attachType("PROSPECTUS", "产品说明书", 1)));

        ProductFileCatalogVO catalog = productFileService.catalog(PRODUCT_ID);

        ProductFileCatalogItemVO attachment = catalog.getItems().get(2);
        assertEquals("GENERATED", attachment.getStatus());
        assertEquals(2, attachment.getVersionNo().intValue());
        assertEquals(2, attachment.getVersionCount().intValue());
        assertTrue(attachment.isCanGenerate());
        assertTrue(attachment.isCanUpload());
        assertTrue(attachment.isCanRegenerate());
        assertTrue(attachment.isCanPreview());
        assertTrue(attachment.isCanDownload());
        assertFalse(attachment.isCanDelete());
        assertNull(attachment.getBlockedReason());
    }

    @Test
    @DisplayName("文件清单：仅可上传的附件类型不出现生成与重新生成入口")
    void catalogShouldHideGenerateForUploadOnlyAttachment() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(USER_ID));
        when(issueInfoService.completeness(PRODUCT_ID)).thenReturn(completeness(true));
        when(prdProductFileMapper.selectList(any())).thenReturn(List.of());
        when(prdAttachTypeMapper.selectList(any())).thenReturn(List.of(attachType("SCAN_COPY", "扫描件", 0)));

        ProductFileCatalogItemVO attachment = productFileService.catalog(PRODUCT_ID).getItems().get(2);

        assertFalse(attachment.isCanGenerate());
        assertTrue(attachment.isCanUpload());
        assertFalse(attachment.isCanRegenerate());
        assertFalse(attachment.isCanDelete());
    }

    @Test
    @DisplayName("预览：返回文件柜预签名地址（R-031）")
    void previewShouldReturnPresignUrl() {
        when(prdProductMapper.selectById(PRODUCT_ID)).thenReturn(product(USER_ID));
        when(prdProductFileMapper.selectById(FILE_RECORD_ID)).thenReturn(file("ATTACHMENT", 0));
        when(productFileGateway.presignDownload(8801L)).thenReturn("https://oss.example.com/f/8801");

        String url = productFileService.preview(PRODUCT_ID, FILE_RECORD_ID);

        assertEquals("https://oss.example.com/f/8801", url);
    }

    private ProductFileQueryDTO query() {
        ProductFileQueryDTO query = new ProductFileQueryDTO();
        query.setProductId(PRODUCT_ID);
        return query;
    }

    private IssueCompletenessVO completeness(boolean complete) {
        IssueCompletenessVO vo = new IssueCompletenessVO();
        vo.setComplete(complete);
        return vo;
    }

    private PrdAttachType attachType(String attachCode, String attachName, int generableFlag) {
        PrdAttachType type = new PrdAttachType();
        type.setId(7201L);
        type.setProdTypeId(TYPE_ID);
        type.setAttachCode(attachCode);
        type.setAttachName(attachName);
        type.setRequiredFlag(1);
        type.setGenerableFlag(generableFlag);
        type.setSortNo(10);
        type.setStatus("ENABLED");
        return type;
    }

    private PrdProduct product(Long ownerUserId) {
        PrdProduct product = new PrdProduct();
        product.setId(PRODUCT_ID);
        product.setProdCode("P001");
        product.setProdName("稳利存款");
        product.setProdTypeId(TYPE_ID);
        product.setOwnerUserId(ownerUserId);
        return product;
    }

    private PrdProductFile file(String fileType, int refFlag) {
        PrdProductFile file = new PrdProductFile();
        file.setId(FILE_RECORD_ID);
        file.setProductId(PRODUCT_ID);
        file.setFileCode("APPROVAL".equals(fileType) ? "PRODUCT_ISSUE_APPROVAL_9001" : ATTACH_FILE_CODE);
        file.setFileName("稳利存款-募集说明书.txt");
        file.setFileType(fileType);
        file.setAttachCode("ATTACHMENT".equals(fileType) ? "PROSPECTUS" : null);
        file.setSourceType("GENERATED");
        file.setFileId(8801L);
        file.setVersionNo(1);
        file.setRefFlag(refFlag);
        file.setStatus("ENABLED");
        return file;
    }
}
