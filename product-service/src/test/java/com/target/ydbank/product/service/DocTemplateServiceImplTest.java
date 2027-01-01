package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.dto.DocPlaceholderMapDTO;
import com.target.ydbank.product.dto.DocTemplateContentVO;
import com.target.ydbank.product.dto.DocTemplateLogicDTO;
import com.target.ydbank.product.dto.DocTemplateParamDTO;
import com.target.ydbank.product.dto.DocTemplateUpdateDTO;
import com.target.ydbank.product.dto.DocTemplateUploadDTO;
import com.target.ydbank.product.dto.DocTemplateVO;
import com.target.ydbank.product.entity.PrdDocPlaceholder;
import com.target.ydbank.product.entity.PrdDocTemplate;
import com.target.ydbank.product.entity.PrdDocTemplateParam;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
import com.target.ydbank.product.mapper.PrdDocPlaceholderMapper;
import com.target.ydbank.product.mapper.PrdDocTemplateMapper;
import com.target.ydbank.product.mapper.PrdDocTemplateParamMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.DocDataScript;
import com.target.ydbank.product.support.DocPlaceholderScanner;
import com.target.ydbank.product.support.DocScriptExecutor;
import com.target.ydbank.product.support.DocScriptRegistry;
import com.target.ydbank.product.support.DocTemplateLogicResolver;
import com.target.ydbank.product.support.DocTemplateRenderer;
import com.target.ydbank.product.support.ProductFileGateway;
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

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 文档模板管理单元测试：占位符自动识别、取数逻辑必需入参、映射完整性与启用校验、
 * 取数脚本只能选已注册脚本、模板被引用不可删除（《产品中心》11.6、R-029、R-030）。
 */
@ExtendWith(MockitoExtension.class)
class DocTemplateServiceImplTest {

    private static final Long USER_ID = 1001L;

    private static final Long TEMPLATE_ID = 8101L;

    private static final Long FILE_ID = 9001L;

    private static final String IDEMPOTENT_KEY = "idem-doc-001";

    private static final String TEMPLATE_CODE = "TPL_PROSPECTUS";

    private static final String CONTENT = "发行说明书 ${prodName}，起存 ${minAmount}";

    @Mock
    private PrdDocTemplateMapper prdDocTemplateMapper;

    @Mock
    private PrdDocPlaceholderMapper prdDocPlaceholderMapper;

    @Mock
    private PrdDocTemplateParamMapper prdDocTemplateParamMapper;

    @Mock
    private PrdTypeMapper prdTypeMapper;

    @Mock
    private PrdAttachTypeMapper prdAttachTypeMapper;

    @Mock
    private PrdProductMapper prdProductMapper;

    @Mock
    private PrdProductExtMapper prdProductExtMapper;

    @Mock
    private ProductFileGateway productFileGateway;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private DocTemplateServiceImpl docTemplateService;

    @BeforeEach
    void setUp() {
        DocScriptRegistry registry = new DocScriptRegistry(List.of(new TestScript()));
        DocScriptExecutor executor = new DocScriptExecutor(registry);
        DocTemplateLogicResolver resolver = new DocTemplateLogicResolver(List.of(), prdDocTemplateParamMapper, registry);
        DocPlaceholderScanner scanner = new DocPlaceholderScanner();
        docTemplateService = new DocTemplateServiceImpl(prdDocTemplateMapper, prdDocPlaceholderMapper,
                prdDocTemplateParamMapper, prdTypeMapper, prdAttachTypeMapper, prdProductMapper, prdProductExtMapper,
                productFileGateway, registry, resolver, new DocTemplateRenderer(executor, resolver, scanner),
                scanner, redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        UserContextHolder.set(USER_ID);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("上传模板：登记模板文件、自动识别 ${} 占位符并初始停用")
    void uploadShouldScanPlaceholders() {
        when(prdDocTemplateMapper.countByCode(TEMPLATE_CODE)).thenReturn(0);
        when(productFileGateway.registerDocTemplateFile(any(), anyLong())).thenReturn(FILE_ID);

        Long templateId = docTemplateService.upload(uploadDTO(CONTENT), IDEMPOTENT_KEY);

        ArgumentCaptor<PrdDocTemplate> templateCaptor = ArgumentCaptor.forClass(PrdDocTemplate.class);
        verify(prdDocTemplateMapper).insert(templateCaptor.capture());
        assertEquals("DISABLED", templateCaptor.getValue().getStatus());
        assertEquals(FILE_ID, templateCaptor.getValue().getFileId());
        ArgumentCaptor<PrdDocPlaceholder> placeholderCaptor = ArgumentCaptor.forClass(PrdDocPlaceholder.class);
        verify(prdDocPlaceholderMapper, times(2)).insert(placeholderCaptor.capture());
        List<PrdDocPlaceholder> placeholders = placeholderCaptor.getAllValues();
        assertEquals("prodName", placeholders.get(0).getPlaceholderCode());
        assertEquals("minAmount", placeholders.get(1).getPlaceholderCode());
        assertEquals(0, placeholders.get(0).getMappedFlag());
        assertEquals(templateId, placeholders.get(0).getTemplateId());
    }

    @Test
    @DisplayName("上传模板：模板编码重复拒绝")
    void uploadShouldRejectDuplicatedCode() {
        when(prdDocTemplateMapper.countByCode(TEMPLATE_CODE)).thenReturn(1);

        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.upload(uploadDTO(CONTENT), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DOC_TEMPLATE_CODE_DUPLICATED.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("配置取数逻辑：未覆盖脚本声明的必需入参即拒绝")
    void saveLogicShouldRejectMissingParam() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template(TestScript.CODE));

        DocTemplateLogicDTO dto = new DocTemplateLogicDTO();
        dto.setScriptCode(TestScript.CODE);
        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.saveLogic(TEMPLATE_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DOC_TEMPLATE_PARAM_REQUIRED.getCode(), exception.getCode());
        assertTrue(exception.getMessage().contains(TestScript.PARAM_PRODUCT_ID));
        verify(prdDocTemplateParamMapper, never()).insert(any(PrdDocTemplateParam.class));
    }

    @Test
    @DisplayName("配置取数逻辑：入参不属于取数逻辑即拒绝")
    void saveLogicShouldRejectUndeclaredParam() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template(TestScript.CODE));

        DocTemplateLogicDTO dto = new DocTemplateLogicDTO();
        dto.setScriptCode(TestScript.CODE);
        dto.setParams(List.of(paramDTO("prodId", "PRODUCT_FIELD", "productId", null)));
        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.saveLogic(TEMPLATE_ID, dto, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("配置取数逻辑：脚本变更时重置占位符映射并保存入参绑定")
    void saveLogicShouldResetMapping() {
        PrdDocTemplate template = template(null);
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template);
        when(prdDocTemplateMapper.updateById(any(PrdDocTemplate.class))).thenReturn(1);

        DocTemplateLogicDTO dto = new DocTemplateLogicDTO();
        dto.setScriptCode(TestScript.CODE);
        dto.setParams(List.of(paramDTO(TestScript.PARAM_PRODUCT_ID, "PRODUCT_FIELD", "productId", null)));
        docTemplateService.saveLogic(TEMPLATE_ID, dto, IDEMPOTENT_KEY);

        verify(prdDocTemplateParamMapper).logicDeleteByTemplate(TEMPLATE_ID, USER_ID);
        verify(prdDocPlaceholderMapper).resetMappingByTemplate(TEMPLATE_ID, USER_ID);
        ArgumentCaptor<PrdDocTemplateParam> captor = ArgumentCaptor.forClass(PrdDocTemplateParam.class);
        verify(prdDocTemplateParamMapper).insert(captor.capture());
        assertEquals(TestScript.PARAM_PRODUCT_ID, captor.getValue().getParamCode());
        assertEquals("productId", captor.getValue().getFieldCode());
    }

    @Test
    @DisplayName("占位符映射：结果字段不属于取数逻辑输出即拒绝")
    void mapPlaceholdersShouldRejectUnknownResultField() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template(TestScript.CODE));
        when(prdDocTemplateParamMapper.selectByTemplate(TEMPLATE_ID)).thenReturn(List.of(boundProductId()));
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID)).thenReturn(List.of(placeholder("prodName", 0)));

        DocPlaceholderMapDTO mapping = new DocPlaceholderMapDTO();
        mapping.setPlaceholderCode("prodName");
        mapping.setFieldCode("prod_code");
        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.mapPlaceholders(TEMPLATE_ID, List.of(mapping), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DOC_TEMPLATE_RESULT_FIELD_INVALID.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("占位符映射：结果字段有效时标记为已映射")
    void mapPlaceholdersShouldMarkMapped() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template(TestScript.CODE));
        when(prdDocTemplateParamMapper.selectByTemplate(TEMPLATE_ID)).thenReturn(List.of(boundProductId()));
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID)).thenReturn(List.of(placeholder("prodName", 0)));
        when(prdDocPlaceholderMapper.updateById(any(PrdDocPlaceholder.class))).thenReturn(1);

        DocPlaceholderMapDTO mapping = new DocPlaceholderMapDTO();
        mapping.setPlaceholderCode("prodName");
        mapping.setFieldCode("prodName");
        docTemplateService.mapPlaceholders(TEMPLATE_ID, List.of(mapping), IDEMPOTENT_KEY);

        ArgumentCaptor<PrdDocPlaceholder> captor = ArgumentCaptor.forClass(PrdDocPlaceholder.class);
        verify(prdDocPlaceholderMapper).updateById(captor.capture());
        assertEquals(1, captor.getValue().getMappedFlag());
        assertEquals("prodName", captor.getValue().getFieldCode());
    }

    @Test
    @DisplayName("启用模板：存在未映射占位符不可启用")
    void enableShouldRejectUnmappedPlaceholder() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template(TestScript.CODE));
        when(prdDocTemplateParamMapper.selectByTemplate(TEMPLATE_ID)).thenReturn(List.of(boundProductId()));
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID)).thenReturn(List.of(
                placeholder("prodName", 1), placeholder("minAmount", 0)));

        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.enable(TEMPLATE_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DOC_TEMPLATE_PLACEHOLDER_UNMAPPED.getCode(), exception.getCode());
        assertTrue(exception.getMessage().contains("minAmount"));
        verify(prdDocTemplateMapper, never()).casUpdateStatus(anyLong(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("启用模板：可生成模板必须绑定已注册脚本")
    void enableShouldRejectMissingScript() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template(null));

        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.enable(TEMPLATE_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DOC_TEMPLATE_SCRIPT_REQUIRED.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("启用模板：必需入参未配置不可启用")
    void enableShouldRejectMissingParam() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template(TestScript.CODE));
        when(prdDocTemplateParamMapper.selectByTemplate(TEMPLATE_ID)).thenReturn(List.of());

        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.enable(TEMPLATE_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DOC_TEMPLATE_PARAM_REQUIRED.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("启用模板：取数逻辑与映射齐备时条件更新状态")
    void enableShouldCasUpdateStatus() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template(TestScript.CODE));
        when(prdDocTemplateParamMapper.selectByTemplate(TEMPLATE_ID)).thenReturn(List.of(boundProductId()));
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID)).thenReturn(List.of(
                placeholder("prodName", 1), placeholder("minAmount", 1)));
        when(prdDocTemplateMapper.casUpdateStatus(TEMPLATE_ID, "DISABLED", "ENABLED", USER_ID)).thenReturn(1);

        docTemplateService.enable(TEMPLATE_ID, IDEMPOTENT_KEY);

        verify(prdDocTemplateMapper).casUpdateStatus(TEMPLATE_ID, "DISABLED", "ENABLED", USER_ID);
    }

    @Test
    @DisplayName("删除模板：已被附件类型引用时拒绝")
    void deleteShouldRejectReferencedTemplate() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template(TestScript.CODE));
        when(prdAttachTypeMapper.selectCount(any())).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.delete(TEMPLATE_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
        verify(prdDocTemplateMapper, never()).deleteById(any(PrdDocTemplate.class));
    }

    @Test
    @DisplayName("修改模板：替换模板文件时重新识别占位符并重置映射")
    void updateShouldRescanPlaceholders() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template(TestScript.CODE));
        when(prdDocTemplateMapper.updateById(any(PrdDocTemplate.class))).thenReturn(1);
        when(productFileGateway.registerDocTemplateFile(any(), anyLong())).thenReturn(FILE_ID);

        DocTemplateUpdateDTO dto = new DocTemplateUpdateDTO();
        dto.setTemplateName("发行说明书 V2");
        dto.setFileName("发行说明书 V2.txt");
        dto.setStorageBucket("ydbank-product");
        dto.setStoragePath("template/9101/v2.txt");
        dto.setSizeBytes(2048L);
        dto.setContent("新版 ${prodName}");
        docTemplateService.update(TEMPLATE_ID, dto, IDEMPOTENT_KEY);

        verify(prdDocPlaceholderMapper).logicDeleteByTemplate(TEMPLATE_ID, USER_ID);
        ArgumentCaptor<PrdDocPlaceholder> captor = ArgumentCaptor.forClass(PrdDocPlaceholder.class);
        verify(prdDocPlaceholderMapper).insert(captor.capture());
        assertEquals("prodName", captor.getValue().getPlaceholderCode());
        assertEquals(TEMPLATE_ID, captor.getValue().getTemplateId());
    }

    @Test
    @DisplayName("模板详情：返回必需入参、结果字段与占位符映射")
    void detailShouldExposeLogic() {
        PrdDocTemplate template = template(TestScript.CODE);
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template);
        when(prdDocTemplateParamMapper.selectByTemplate(TEMPLATE_ID)).thenReturn(List.of(boundProductId()));
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID))
                .thenReturn(List.of(placeholder("prodName", 1), placeholder("minAmount", 1)));
        when(prdDocPlaceholderMapper.countByTemplate(TEMPLATE_ID)).thenReturn(2);
        when(prdDocPlaceholderMapper.countUnmapped(TEMPLATE_ID)).thenReturn(0);

        DocTemplateVO vo = docTemplateService.get(TEMPLATE_ID);

        assertEquals(TestScript.CODE, vo.getScriptCode());
        assertEquals("测试脚本", vo.getScriptName());
        assertEquals(1, vo.getRequiredParams().size());
        assertEquals(List.of("prodName", "minAmount"), vo.getResultFields());
        assertEquals(2, vo.getPlaceholders().size());
        assertEquals(0, vo.getUnmappedCount());
        assertEquals(Boolean.FALSE, vo.getLogicOverridden());
    }

    @Test
    @DisplayName("预览模板：未指定产品时返回原始正文并列出全部占位符")
    void previewShouldReturnRawContentWithoutProduct() {
        PrdDocTemplate template = template(TestScript.CODE);
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template);
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID))
                .thenReturn(List.of(placeholder("prodName", 1), placeholder("minAmount", 1)));

        DocTemplateContentVO result = docTemplateService.preview(TEMPLATE_ID, null);

        assertEquals(CONTENT, result.getContent());
        assertEquals(List.of("prodName", "minAmount"), result.getUnresolvedPlaceholders());
    }

    private DocTemplateUploadDTO uploadDTO(String content) {
        DocTemplateUploadDTO dto = new DocTemplateUploadDTO();
        dto.setTemplateCode(TEMPLATE_CODE);
        dto.setTemplateName("发行说明书");
        dto.setTemplateType("GENERATABLE");
        dto.setFileName("发行说明书.txt");
        dto.setStorageBucket("ydbank-product");
        dto.setStoragePath("template/9101/v1.txt");
        dto.setSizeBytes(1024L);
        dto.setContent(content);
        return dto;
    }

    private PrdDocTemplate template(String scriptCode) {
        PrdDocTemplate template = new PrdDocTemplate();
        template.setId(TEMPLATE_ID);
        template.setTemplateCode(TEMPLATE_CODE);
        template.setTemplateName("发行说明书");
        template.setTemplateType("GENERATABLE");
        template.setScriptCode(scriptCode);
        template.setContent(CONTENT);
        template.setStatus("DISABLED");
        return template;
    }

    private PrdDocPlaceholder placeholder(String code, int mappedFlag) {
        PrdDocPlaceholder placeholder = new PrdDocPlaceholder();
        placeholder.setId((long) code.hashCode());
        placeholder.setTemplateId(TEMPLATE_ID);
        placeholder.setPlaceholderCode(code);
        placeholder.setFieldCode(mappedFlag == 1 ? code : null);
        placeholder.setMappedFlag(mappedFlag);
        return placeholder;
    }

    private PrdDocTemplateParam boundProductId() {
        PrdDocTemplateParam param = new PrdDocTemplateParam();
        param.setTemplateId(TEMPLATE_ID);
        param.setParamCode(TestScript.PARAM_PRODUCT_ID);
        param.setValueSource("PRODUCT_FIELD");
        param.setFieldCode("productId");
        return param;
    }

    private DocTemplateParamDTO paramDTO(String paramCode, String valueSource, String fieldCode, String constValue) {
        DocTemplateParamDTO dto = new DocTemplateParamDTO();
        dto.setParamCode(paramCode);
        dto.setValueSource(valueSource);
        dto.setFieldCode(fieldCode);
        dto.setConstValue(constValue);
        return dto;
    }

    /**
     * 测试用脚本：产品 ID 入参，输出产品名称与起存金额。
     */
    private static class TestScript implements DocDataScript {

        private static final String CODE = "TEST_SCRIPT";

        private static final String PARAM_PRODUCT_ID = "productId";

        @Override
        public String getCode() {
            return CODE;
        }

        @Override
        public String getName() {
            return "测试脚本";
        }

        @Override
        public String getDescription() {
            return "仅用于单元测试";
        }

        @Override
        public List<String> getParamCodes() {
            return List.of(PARAM_PRODUCT_ID);
        }

        @Override
        public List<String> getOutputFields() {
            return List.of("prodName", "minAmount");
        }

        @Override
        public List<String> getWhitelistedTables() {
            return List.of("prd_product");
        }

        @Override
        public Map<String, String> execute(Map<String, String> params) {
            return Map.of("prodName", "稳利存款", "minAmount", "1000");
        }
    }
}
