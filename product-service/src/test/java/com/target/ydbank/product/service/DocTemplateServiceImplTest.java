package com.target.ydbank.product.service;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.dto.DocPlaceholderMapDTO;
import com.target.ydbank.product.dto.DocTemplateContentVO;
import com.target.ydbank.product.dto.DocTemplateUpdateDTO;
import com.target.ydbank.product.dto.DocTemplateUploadDTO;
import com.target.ydbank.product.entity.PrdDocPlaceholder;
import com.target.ydbank.product.entity.PrdDocTemplate;
import com.target.ydbank.product.enums.PlaceholderSourceType;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
import com.target.ydbank.product.mapper.PrdDocPlaceholderMapper;
import com.target.ydbank.product.mapper.PrdDocTemplateMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.DocDataScript;
import com.target.ydbank.product.support.DocPlaceholderScanner;
import com.target.ydbank.product.support.DocScriptExecutor;
import com.target.ydbank.product.support.DocScriptRegistry;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 文档模板管理单元测试：占位符扫描、未映射不可启用、取数脚本只能选已注册脚本、
 * 模板被引用不可删除、模板变更重新扫描（《产品中心》11.6、R-029/R-030）。
 */
@ExtendWith(MockitoExtension.class)
class DocTemplateServiceImplTest {

    private static final Long USER_ID = 1001L;

    private static final Long TEMPLATE_ID = 8101L;

    private static final Long FILE_ID = 9001L;

    private static final String IDEMPOTENT_KEY = "idem-doc-001";

    private static final String TEMPLATE_CODE = "TPL_PROSPECTUS";

    @Mock
    private PrdDocTemplateMapper prdDocTemplateMapper;

    @Mock
    private PrdDocPlaceholderMapper prdDocPlaceholderMapper;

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
        DocDataScript script = new TestScript();
        DocScriptRegistry registry = new DocScriptRegistry(List.of(script));
        DocScriptExecutor executor = new DocScriptExecutor(registry);
        docTemplateService = new DocTemplateServiceImpl(prdDocTemplateMapper, prdDocPlaceholderMapper,
                prdTypeMapper, prdAttachTypeMapper, prdProductMapper, prdProductExtMapper, productFileGateway,
                registry, new DocTemplateRenderer(executor), new DocPlaceholderScanner(), redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        UserContextHolder.set(USER_ID);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    @DisplayName("上传模板：登记模板文件、扫描 ${} 占位符并初始停用")
    void uploadShouldScanPlaceholders() {
        when(prdDocTemplateMapper.countByCode(TEMPLATE_CODE)).thenReturn(0);
        when(productFileGateway.registerDocTemplateFile(any(), anyLong())).thenReturn(FILE_ID);

        Long templateId = docTemplateService.upload(uploadDTO("发行说明书 ${prodName}，起存 ${minAmount}"), IDEMPOTENT_KEY);

        ArgumentCaptor<PrdDocTemplate> templateCaptor = ArgumentCaptor.forClass(PrdDocTemplate.class);
        verify(prdDocTemplateMapper).insert(templateCaptor.capture());
        assertEquals("DISABLED", templateCaptor.getValue().getStatus());
        assertEquals(FILE_ID, templateCaptor.getValue().getFileId());
        ArgumentCaptor<PrdDocPlaceholder> placeholderCaptor = ArgumentCaptor.forClass(PrdDocPlaceholder.class);
        verify(prdDocPlaceholderMapper, org.mockito.Mockito.times(2)).insert(placeholderCaptor.capture());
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
                () -> docTemplateService.upload(uploadDTO("${prodName}"), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DOC_TEMPLATE_CODE_DUPLICATED.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("启用模板：占位符未完成映射不可启用")
    void enableShouldRejectUnmappedPlaceholder() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template("GENERATABLE", TestScript.CODE));
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID))
                .thenReturn(List.of(placeholder("prodName", 0)));

        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.enable(TEMPLATE_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DOC_TEMPLATE_PLACEHOLDER_UNMAPPED.getCode(), exception.getCode());
        verify(prdDocTemplateMapper, never()).casUpdateStatus(anyLong(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("启用模板：可生成模板必须绑定已注册脚本")
    void enableShouldRejectMissingScript() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template("GENERATABLE", null));

        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.enable(TEMPLATE_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.DOC_TEMPLATE_SCRIPT_REQUIRED.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("启用模板：映射完成且脚本已注册时条件更新状态")
    void enableShouldCasUpdateStatus() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template("GENERATABLE", TestScript.CODE));
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID))
                .thenReturn(List.of(placeholder("prodName", 1)));
        when(prdDocTemplateMapper.casUpdateStatus(TEMPLATE_ID, "DISABLED", "ENABLED", USER_ID)).thenReturn(1);

        docTemplateService.enable(TEMPLATE_ID, IDEMPOTENT_KEY);

        verify(prdDocTemplateMapper).casUpdateStatus(TEMPLATE_ID, "DISABLED", "ENABLED", USER_ID);
    }

    @Test
    @DisplayName("占位符映射：脚本来源必须给出映射字段，成功标记为已映射")
    void mapPlaceholdersShouldMarkMapped() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template("GENERATABLE", TestScript.CODE));
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID))
                .thenReturn(List.of(placeholder("prodName", 0)));
        when(prdDocPlaceholderMapper.updateById(any(PrdDocPlaceholder.class))).thenReturn(1);

        DocPlaceholderMapDTO mapping = new DocPlaceholderMapDTO();
        mapping.setPlaceholderCode("prodName");
        mapping.setSourceType(PlaceholderSourceType.SCRIPT.name());
        mapping.setFieldCode("prodName");
        docTemplateService.mapPlaceholders(TEMPLATE_ID, List.of(mapping), IDEMPOTENT_KEY);

        ArgumentCaptor<PrdDocPlaceholder> captor = ArgumentCaptor.forClass(PrdDocPlaceholder.class);
        verify(prdDocPlaceholderMapper).updateById(captor.capture());
        assertEquals(1, captor.getValue().getMappedFlag());
        assertEquals("prodName", captor.getValue().getFieldCode());
    }

    @Test
    @DisplayName("占位符映射：脚本来源缺少映射字段拒绝")
    void mapPlaceholdersShouldRejectMissingFieldCode() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template("GENERATABLE", TestScript.CODE));
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID))
                .thenReturn(List.of(placeholder("prodName", 0)));

        DocPlaceholderMapDTO mapping = new DocPlaceholderMapDTO();
        mapping.setPlaceholderCode("prodName");
        mapping.setSourceType(PlaceholderSourceType.SCRIPT.name());

        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.mapPlaceholders(TEMPLATE_ID, List.of(mapping), IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
    }

    @Test
    @DisplayName("删除模板：已被附件类型引用时拒绝")
    void deleteShouldRejectReferencedTemplate() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template("GENERATABLE", TestScript.CODE));
        when(prdAttachTypeMapper.selectCount(any())).thenReturn(1L);

        BizException exception = assertThrows(BizException.class,
                () -> docTemplateService.delete(TEMPLATE_ID, IDEMPOTENT_KEY));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), exception.getCode());
        verify(prdDocTemplateMapper, never()).deleteById(any(PrdDocTemplate.class));
    }

    @Test
    @DisplayName("修改模板：传入正文重新扫描占位符并重置映射")
    void updateShouldRescanPlaceholders() {
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template("GENERATABLE", TestScript.CODE));
        when(prdDocTemplateMapper.updateById(any(PrdDocTemplate.class))).thenReturn(1);

        DocTemplateUpdateDTO dto = new DocTemplateUpdateDTO();
        dto.setTemplateName("发行说明书");
        dto.setScriptCode(TestScript.CODE);
        dto.setContent("新版 ${prodName}");
        docTemplateService.update(TEMPLATE_ID, dto, IDEMPOTENT_KEY);

        verify(prdDocPlaceholderMapper).logicDeleteByTemplate(TEMPLATE_ID, USER_ID);
        ArgumentCaptor<PrdDocPlaceholder> captor = ArgumentCaptor.forClass(PrdDocPlaceholder.class);
        verify(prdDocPlaceholderMapper).insert(captor.capture());
        assertEquals("prodName", captor.getValue().getPlaceholderCode());
        assertEquals(TEMPLATE_ID, captor.getValue().getTemplateId());
    }

    @Test
    @DisplayName("预览模板：未指定产品时仅替换常量占位符")
    void previewShouldRenderConstantsOnly() {
        PrdDocTemplate template = template("GENERATABLE", TestScript.CODE);
        template.setContent("产品：${prodName}，版本：${version}");
        when(prdDocTemplateMapper.selectById(TEMPLATE_ID)).thenReturn(template);
        PrdDocPlaceholder constant = placeholder("version", 1);
        constant.setSourceType(PlaceholderSourceType.CONSTANT.name());
        constant.setDefaultValue("V1");
        when(prdDocPlaceholderMapper.selectByTemplate(TEMPLATE_ID))
                .thenReturn(List.of(placeholder("prodName", 1), constant));

        DocTemplateContentVO result = docTemplateService.preview(TEMPLATE_ID, null);

        assertEquals("产品：，版本：V1", result.getContent());
        assertTrue(result.getUnmappedPlaceholders().isEmpty());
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
        dto.setScriptCode(TestScript.CODE);
        return dto;
    }

    private PrdDocTemplate template(String templateType, String scriptCode) {
        PrdDocTemplate template = new PrdDocTemplate();
        template.setId(TEMPLATE_ID);
        template.setTemplateCode(TEMPLATE_CODE);
        template.setTemplateName("发行说明书");
        template.setTemplateType(templateType);
        template.setScriptCode(scriptCode);
        template.setStatus("DISABLED");
        return template;
    }

    private PrdDocPlaceholder placeholder(String code, int mappedFlag) {
        PrdDocPlaceholder placeholder = new PrdDocPlaceholder();
        placeholder.setId((long) code.hashCode());
        placeholder.setTemplateId(TEMPLATE_ID);
        placeholder.setPlaceholderCode(code);
        placeholder.setSourceType(PlaceholderSourceType.SCRIPT.name());
        placeholder.setFieldCode(code);
        placeholder.setMappedFlag(mappedFlag);
        return placeholder;
    }

    /**
     * 测试用脚本：输出固定字段值，声明白名单表。
     */
    private static class TestScript implements DocDataScript {

        private static final String CODE = "TEST_SCRIPT";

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
            return List.of("productId");
        }

        @Override
        public List<String> getOutputFields() {
            return List.of("prodName");
        }

        @Override
        public List<String> getWhitelistedTables() {
            return List.of("prd_product");
        }

        @Override
        public Map<String, String> execute(Map<String, String> params) {
            return Map.of("prodName", "稳利存款");
        }
    }
}
