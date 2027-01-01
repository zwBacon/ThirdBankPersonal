package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import com.target.ydbank.product.dto.DocPlaceholderMapDTO;
import com.target.ydbank.product.dto.DocPlaceholderVO;
import com.target.ydbank.product.dto.DocScriptVO;
import com.target.ydbank.product.dto.DocTemplateContentVO;
import com.target.ydbank.product.dto.DocTemplateLogicDTO;
import com.target.ydbank.product.dto.DocTemplateParamDTO;
import com.target.ydbank.product.dto.DocTemplateParamVO;
import com.target.ydbank.product.dto.DocTemplateQueryDTO;
import com.target.ydbank.product.dto.DocTemplateUpdateDTO;
import com.target.ydbank.product.dto.DocTemplateUploadDTO;
import com.target.ydbank.product.dto.DocTemplateVO;
import com.target.ydbank.product.entity.PrdAttachType;
import com.target.ydbank.product.entity.PrdDocPlaceholder;
import com.target.ydbank.product.entity.PrdDocTemplate;
import com.target.ydbank.product.entity.PrdDocTemplateParam;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductExt;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.enums.DocParamSource;
import com.target.ydbank.product.enums.DocTemplateType;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
import com.target.ydbank.product.mapper.PrdDocPlaceholderMapper;
import com.target.ydbank.product.mapper.PrdDocTemplateMapper;
import com.target.ydbank.product.mapper.PrdDocTemplateParamMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.DocDataScript;
import com.target.ydbank.product.support.DocParamBinding;
import com.target.ydbank.product.support.DocPlaceholderScanner;
import com.target.ydbank.product.support.DocScriptRegistry;
import com.target.ydbank.product.support.DocTemplateLogic;
import com.target.ydbank.product.support.DocTemplateLogicResolver;
import com.target.ydbank.product.support.DocTemplateRenderer;
import com.target.ydbank.product.support.ProductFieldSupport;
import com.target.ydbank.product.support.ProductFileGateway;
import com.target.ydbank.product.support.UserContextHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 文档模板管理实现。
 * <p>
 * 关键约束：上传后自动识别 ${} 占位符；取数逻辑只能选已注册脚本并须配置全部必需入参；
 * 占位符全部完成映射且结果字段有效才可启用，生成文件时缺参或映射不完整直接失败；
 * 页面配置的取数逻辑只是默认取值逻辑，可被开发人员以代码覆盖（{@link DocTemplateLogicResolver}）；
 * 模板变更只影响后续生成，不影响已生成文件；写操作携带幂等键（R-035），状态流转条件更新（R-034）。
 */
@Service
public class DocTemplateServiceImpl implements DocTemplateService {

    /** 上传模板幂等业务类型 */
    private static final String BIZ_TYPE_UPLOAD = "PRODUCT_DOC_TEMPLATE_UPLOAD";

    /** 修改模板幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "PRODUCT_DOC_TEMPLATE_UPDATE";

    /** 取数逻辑配置幂等业务类型 */
    private static final String BIZ_TYPE_LOGIC = "PRODUCT_DOC_TEMPLATE_LOGIC";

    /** 占位符映射幂等业务类型 */
    private static final String BIZ_TYPE_MAPPING = "PRODUCT_DOC_TEMPLATE_MAPPING";

    /** 模板状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "PRODUCT_DOC_TEMPLATE_STATUS";

    /** 删除模板幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "PRODUCT_DOC_TEMPLATE_DELETE";

    /** 占位符已完成映射标志 */
    private static final int MAPPED = 1;

    /** 占位符未映射标志 */
    private static final int UNMAPPED = 0;

    /** 模板正文文件名后缀 */
    private static final String TEXT_SUFFIX = ".txt";

    private final PrdDocTemplateMapper prdDocTemplateMapper;

    private final PrdDocPlaceholderMapper prdDocPlaceholderMapper;

    private final PrdDocTemplateParamMapper prdDocTemplateParamMapper;

    private final PrdTypeMapper prdTypeMapper;

    private final PrdAttachTypeMapper prdAttachTypeMapper;

    private final PrdProductMapper prdProductMapper;

    private final PrdProductExtMapper prdProductExtMapper;

    private final ProductFileGateway productFileGateway;

    private final DocScriptRegistry docScriptRegistry;

    private final DocTemplateLogicResolver docTemplateLogicResolver;

    private final DocTemplateRenderer docTemplateRenderer;

    private final DocPlaceholderScanner docPlaceholderScanner;

    private final StringRedisTemplate redisTemplate;

    public DocTemplateServiceImpl(PrdDocTemplateMapper prdDocTemplateMapper,
                                  PrdDocPlaceholderMapper prdDocPlaceholderMapper,
                                  PrdDocTemplateParamMapper prdDocTemplateParamMapper,
                                  PrdTypeMapper prdTypeMapper,
                                  PrdAttachTypeMapper prdAttachTypeMapper,
                                  PrdProductMapper prdProductMapper,
                                  PrdProductExtMapper prdProductExtMapper,
                                  ProductFileGateway productFileGateway,
                                  DocScriptRegistry docScriptRegistry,
                                  DocTemplateLogicResolver docTemplateLogicResolver,
                                  DocTemplateRenderer docTemplateRenderer,
                                  DocPlaceholderScanner docPlaceholderScanner,
                                  StringRedisTemplate redisTemplate) {
        this.prdDocTemplateMapper = prdDocTemplateMapper;
        this.prdDocPlaceholderMapper = prdDocPlaceholderMapper;
        this.prdDocTemplateParamMapper = prdDocTemplateParamMapper;
        this.prdTypeMapper = prdTypeMapper;
        this.prdAttachTypeMapper = prdAttachTypeMapper;
        this.prdProductMapper = prdProductMapper;
        this.prdProductExtMapper = prdProductExtMapper;
        this.productFileGateway = productFileGateway;
        this.docScriptRegistry = docScriptRegistry;
        this.docTemplateLogicResolver = docTemplateLogicResolver;
        this.docTemplateRenderer = docTemplateRenderer;
        this.docPlaceholderScanner = docPlaceholderScanner;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long upload(DocTemplateUploadDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_UPLOAD, idempotentKey, () -> doUpload(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long templateId, DocTemplateUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            doUpdate(templateId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveLogic(Long templateId, DocTemplateLogicDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_LOGIC, idempotentKey, () -> {
            doSaveLogic(templateId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mapPlaceholders(Long templateId, List<DocPlaceholderMapDTO> mappings, String idempotentKey) {
        withIdempotent(BIZ_TYPE_MAPPING, idempotentKey, () -> {
            doMapPlaceholders(templateId, mappings);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long templateId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(templateId, EnableStatus.DISABLED, EnableStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long templateId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(templateId, EnableStatus.ENABLED, EnableStatus.DISABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long templateId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_DELETE, idempotentKey, () -> {
            doDelete(templateId);
            return null;
        });
    }

    @Override
    public DocTemplateVO get(Long templateId) {
        return toVO(requireTemplate(templateId), true);
    }

    @Override
    public Page<DocTemplateVO> page(DocTemplateQueryDTO query) {
        Page<PrdDocTemplate> page = prdDocTemplateMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<PrdDocTemplate>lambdaQuery()
                        .and(StringUtils.hasText(query.getKeyword()), wrapper -> wrapper
                                .like(PrdDocTemplate::getTemplateCode, query.getKeyword())
                                .or()
                                .like(PrdDocTemplate::getTemplateName, query.getKeyword()))
                        .eq(StringUtils.hasText(query.getTemplateType()), PrdDocTemplate::getTemplateType,
                                query.getTemplateType())
                        .eq(query.getProdTypeId() != null, PrdDocTemplate::getProdTypeId, query.getProdTypeId())
                        .eq(StringUtils.hasText(query.getStatus()), PrdDocTemplate::getStatus, query.getStatus())
                        .orderByDesc(PrdDocTemplate::getCreateTime)
                        .orderByDesc(PrdDocTemplate::getId));
        Page<DocTemplateVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(template -> toVO(template, false)).toList());
        return result;
    }

    @Override
    public List<DocScriptVO> listScripts(Long prodTypeId) {
        List<DocScriptVO> scripts = new ArrayList<>();
        for (DocDataScript script : docScriptRegistry.list()) {
            DocScriptVO vo = new DocScriptVO();
            vo.setScriptCode(script.getCode());
            vo.setScriptName(script.getName());
            vo.setDescription(script.getDescription());
            vo.setParamCodes(script.getParamCodes());
            vo.setOutputFields(script.resolveOutputFields(prodTypeId));
            scripts.add(vo);
        }
        return scripts;
    }

    @Override
    public DocTemplateContentVO preview(Long templateId, Long productId) {
        PrdDocTemplate template = requireTemplate(templateId);
        List<PrdDocPlaceholder> placeholders = prdDocPlaceholderMapper.selectByTemplate(templateId);
        DocTemplateContentVO vo;
        if (productId == null || !DocTemplateType.GENERATABLE.name().equals(template.getTemplateType())) {
            // 未指定产品或固定文件模板不做取数，返回原始正文并列出全部占位符
            vo = buildContentVO(template, template.getContent() == null ? "" : template.getContent());
            vo.setUnresolvedPlaceholders(docPlaceholderScanner.scan(template.getContent()));
            return vo;
        }
        String content = docTemplateRenderer.render(template, placeholders, loadFieldValues(productId), productId);
        vo = buildContentVO(template, content);
        vo.setUnresolvedPlaceholders(List.of());
        return vo;
    }

    @Override
    public DocTemplateContentVO download(Long templateId) {
        PrdDocTemplate template = requireTemplate(templateId);
        DocTemplateContentVO vo = buildContentVO(template,
                template.getContent() == null ? "" : template.getContent());
        vo.setUnresolvedPlaceholders(docTemplateRenderer.unmappedCodes(template,
                prdDocPlaceholderMapper.selectByTemplate(templateId)));
        return vo;
    }

    /**
     * 上传模板：编码唯一、产品类型须存在；文件登记后自动识别占位符。
     */
    private Long doUpload(DocTemplateUploadDTO dto) {
        requireUser();
        if (prdDocTemplateMapper.countByCode(dto.getTemplateCode()) > 0) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_CODE_DUPLICATED);
        }
        requireType(dto.getProdTypeId());
        PrdDocTemplate template = new PrdDocTemplate();
        template.setId(IdWorker.getId());
        template.setTemplateCode(dto.getTemplateCode());
        template.setTemplateName(dto.getTemplateName());
        template.setTemplateType(dto.getTemplateType());
        template.setProdTypeId(dto.getProdTypeId());
        template.setContent(dto.getContent());
        template.setStatus(EnableStatus.DISABLED.name());
        template.setRemark(dto.getRemark());
        prdDocTemplateMapper.insert(template);
        Long fileId = productFileGateway.registerDocTemplateFile(dto, template.getId());
        template.setFileId(fileId);
        prdDocTemplateMapper.updateById(template);
        scanPlaceholders(template);
        return template.getId();
    }

    /**
     * 修改模板：编码与类型不可改；替换模板文件时重新识别占位符并重置映射。
     */
    private void doUpdate(Long templateId, DocTemplateUpdateDTO dto) {
        requireUser();
        PrdDocTemplate template = requireTemplate(templateId);
        requireType(dto.getProdTypeId());
        template.setTemplateName(dto.getTemplateName());
        template.setProdTypeId(dto.getProdTypeId());
        template.setRemark(dto.getRemark());
        boolean replaced = StringUtils.hasText(dto.getStoragePath());
        if (replaced) {
            template.setContent(dto.getContent());
        }
        if (prdDocTemplateMapper.updateById(template) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
        if (replaced) {
            Long fileId = productFileGateway.registerDocTemplateFile(toUploadDTO(template, dto), templateId);
            template.setFileId(fileId);
            prdDocTemplateMapper.updateById(template);
            prdDocPlaceholderMapper.logicDeleteByTemplate(templateId, UserContextHolder.get());
            scanPlaceholders(template);
        }
    }

    /**
     * 配置取数逻辑：脚本须已注册，入参须覆盖脚本声明的全部必需入参；脚本变更即重置映射。
     */
    private void doSaveLogic(Long templateId, DocTemplateLogicDTO dto) {
        requireUser();
        PrdDocTemplate template = requireTemplate(templateId);
        requireGeneratable(template);
        DocDataScript script = docScriptRegistry.require(dto.getScriptCode());
        List<String> declared = script.getParamCodes() == null ? List.of() : script.getParamCodes();
        Map<String, DocTemplateParamDTO> provided = new LinkedHashMap<>();
        if (dto.getParams() != null) {
            for (DocTemplateParamDTO param : dto.getParams()) {
                assertParamBinding(declared, param);
                provided.put(param.getParamCode(), param);
            }
        }
        List<String> missing = new ArrayList<>();
        for (String paramCode : declared) {
            if (!provided.containsKey(paramCode)) {
                missing.add(paramCode);
            }
        }
        if (!missing.isEmpty()) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_PARAM_REQUIRED, String.join("、", missing));
        }
        boolean scriptChanged = !script.getCode().equals(template.getScriptCode());
        template.setScriptCode(script.getCode());
        if (prdDocTemplateMapper.updateById(template) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
        Long operatorId = UserContextHolder.get();
        prdDocTemplateParamMapper.logicDeleteByTemplate(templateId, operatorId);
        int sortNo = 0;
        for (String paramCode : declared) {
            DocTemplateParamDTO param = provided.get(paramCode);
            PrdDocTemplateParam entity = new PrdDocTemplateParam();
            entity.setId(IdWorker.getId());
            entity.setTemplateId(templateId);
            entity.setParamCode(paramCode);
            entity.setValueSource(param.getValueSource());
            entity.setFieldCode(trimToNull(param.getFieldCode()));
            entity.setConstValue(trimToNull(param.getConstValue()));
            entity.setSortNo(sortNo++);
            prdDocTemplateParamMapper.insert(entity);
        }
        if (scriptChanged) {
            prdDocPlaceholderMapper.resetMappingByTemplate(templateId, operatorId);
        }
    }

    /**
     * 占位符映射：结果字段须属于取数逻辑解析出的结果字段清单。
     */
    private void doMapPlaceholders(Long templateId, List<DocPlaceholderMapDTO> mappings) {
        requireUser();
        PrdDocTemplate template = requireTemplate(templateId);
        requireGeneratable(template);
        if (mappings == null || mappings.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "占位符映射清单不能为空");
        }
        DocTemplateLogic logic = docTemplateLogicResolver.resolve(template);
        docTemplateLogicResolver.requireScript(logic);
        List<String> resultFields = docTemplateLogicResolver.resultFields(logic, template.getProdTypeId());
        if (resultFields.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "取数逻辑未解析出结果字段，请先配置所属产品类型与取数逻辑");
        }
        Map<String, PrdDocPlaceholder> index = new LinkedHashMap<>();
        for (PrdDocPlaceholder placeholder : prdDocPlaceholderMapper.selectByTemplate(templateId)) {
            index.put(placeholder.getPlaceholderCode(), placeholder);
        }
        for (DocPlaceholderMapDTO mapping : mappings) {
            PrdDocPlaceholder placeholder = index.get(mapping.getPlaceholderCode());
            if (placeholder == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "占位符不存在：" + mapping.getPlaceholderCode());
            }
            String fieldCode = mapping.getFieldCode().trim();
            if (!resultFields.contains(fieldCode)) {
                throw new BizException(ErrorCode.DOC_TEMPLATE_RESULT_FIELD_INVALID,
                        fieldCode + "（占位符 " + mapping.getPlaceholderCode() + "）");
            }
            placeholder.setFieldCode(fieldCode);
            placeholder.setMappedFlag(MAPPED);
            if (prdDocPlaceholderMapper.updateById(placeholder) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
        }
    }

    /**
     * 状态流转：启用前校验取数逻辑、必需入参与占位符覆盖（《产品中心》11.6）。
     */
    private void changeStatus(Long templateId, EnableStatus expected, EnableStatus target) {
        requireUser();
        PrdDocTemplate template = requireTemplate(templateId);
        if (target.name().equals(template.getStatus())) {
            return;
        }
        if (EnableStatus.ENABLED == target) {
            assertEnableable(template);
        }
        if (prdDocTemplateMapper.casUpdateStatus(templateId, expected.name(), target.name(),
                UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 删除模板：已被附件类型引用时拒绝，逻辑删除并同步失效占位符与入参绑定。
     */
    private void doDelete(Long templateId) {
        requireUser();
        PrdDocTemplate template = requireTemplate(templateId);
        Long referenced = prdAttachTypeMapper.selectCount(Wrappers.<PrdAttachType>lambdaQuery()
                .eq(PrdAttachType::getDocTemplateId, templateId));
        if (referenced != null && referenced > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "模板已被附件类型引用，不可删除");
        }
        Long operatorId = UserContextHolder.get();
        prdDocPlaceholderMapper.logicDeleteByTemplate(templateId, operatorId);
        prdDocTemplateParamMapper.logicDeleteByTemplate(templateId, operatorId);
        prdDocTemplateMapper.deleteById(template.getId());
    }

    /**
     * 启用前校验：取数逻辑已绑定、必需入参已配置、占位符全部完成映射且结果字段有效。
     */
    private void assertEnableable(PrdDocTemplate template) {
        if (!DocTemplateType.GENERATABLE.name().equals(template.getTemplateType())) {
            return;
        }
        DocTemplateLogic logic = docTemplateLogicResolver.resolve(template);
        DocDataScript script = docTemplateLogicResolver.requireScript(logic);
        assertParamsBound(logic, script);
        List<String> incomplete = incompletePlaceholders(template, logic);
        if (!incomplete.isEmpty()) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_PLACEHOLDER_UNMAPPED, String.join("、", incomplete));
        }
    }

    /**
     * 必需入参完整性：脚本声明的每个入参都必须有绑定且取值方式完整。
     */
    private void assertParamsBound(DocTemplateLogic logic, DocDataScript script) {
        List<String> missing = new ArrayList<>();
        List<String> declared = script.getParamCodes() == null ? List.of() : script.getParamCodes();
        for (String paramCode : declared) {
            DocParamBinding binding = logic.paramBindings().stream()
                    .filter(item -> paramCode.equals(item.paramCode()))
                    .findFirst().orElse(null);
            if (binding == null || !bindingComplete(binding)) {
                missing.add(paramCode);
            }
        }
        if (!missing.isEmpty()) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_PARAM_REQUIRED, String.join("、", missing));
        }
    }

    /**
     * 占位符覆盖校验：正文中的占位符须全部映射到取数逻辑结果字段。
     */
    private List<String> incompletePlaceholders(PrdDocTemplate template, DocTemplateLogic logic) {
        List<String> resultFields = docTemplateLogicResolver.resultFields(logic, template.getProdTypeId());
        Map<String, PrdDocPlaceholder> index = new LinkedHashMap<>();
        for (PrdDocPlaceholder placeholder : prdDocPlaceholderMapper.selectByTemplate(template.getId())) {
            index.put(placeholder.getPlaceholderCode(), placeholder);
        }
        List<String> incomplete = new ArrayList<>();
        for (String code : docPlaceholderScanner.scan(template.getContent())) {
            PrdDocPlaceholder placeholder = index.get(code);
            if (placeholder == null
                    || !Integer.valueOf(MAPPED).equals(placeholder.getMappedFlag())
                    || !StringUtils.hasText(placeholder.getFieldCode())
                    || !resultFields.contains(placeholder.getFieldCode())) {
                incomplete.add(code);
            }
        }
        return incomplete;
    }

    /**
     * 扫描占位符：仅可生成模板参与扫描，占位符初始未映射。
     */
    private void scanPlaceholders(PrdDocTemplate template) {
        if (!DocTemplateType.GENERATABLE.name().equals(template.getTemplateType())) {
            return;
        }
        List<String> codes = docPlaceholderScanner.scan(template.getContent());
        int sortNo = 0;
        for (String code : codes) {
            PrdDocPlaceholder placeholder = new PrdDocPlaceholder();
            placeholder.setId(IdWorker.getId());
            placeholder.setTemplateId(template.getId());
            placeholder.setPlaceholderCode(code);
            placeholder.setPlaceholderName(code);
            placeholder.setMappedFlag(UNMAPPED);
            placeholder.setSortNo(sortNo++);
            prdDocPlaceholderMapper.insert(placeholder);
        }
    }

    private Map<String, String> loadFieldValues(Long productId) {
        PrdProduct product = prdProductMapper.selectById(productId);
        if (product == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        Map<String, String> values = new LinkedHashMap<>(ProductFieldSupport.collectBaseValues(product));
        for (PrdProductExt ext : prdProductExtMapper.selectByProduct(productId)) {
            if (ext.getFieldValue() != null) {
                values.put(ext.getFieldCode(), ext.getFieldValue());
            }
        }
        return values;
    }

    private DocTemplateContentVO buildContentVO(PrdDocTemplate template, String content) {
        DocTemplateContentVO vo = new DocTemplateContentVO();
        vo.setTemplateId(template.getId());
        vo.setTemplateCode(template.getTemplateCode());
        vo.setFileName(template.getTemplateName() + TEXT_SUFFIX);
        vo.setContent(content);
        return vo;
    }

    /**
     * 视图组装：详情返回取数逻辑、必需入参、结果字段与占位符映射，列表只返回判定可启用所需信息。
     */
    private DocTemplateVO toVO(PrdDocTemplate template, boolean withDetail) {
        DocTemplateVO vo = new DocTemplateVO();
        vo.setId(template.getId());
        vo.setTemplateCode(template.getTemplateCode());
        vo.setTemplateName(template.getTemplateName());
        vo.setTemplateType(template.getTemplateType());
        vo.setProdTypeId(template.getProdTypeId());
        vo.setFileId(template.getFileId());
        vo.setScriptCode(template.getScriptCode());
        vo.setStatus(template.getStatus());
        vo.setRemark(template.getRemark());
        vo.setCreateTime(template.getCreateTime());
        vo.setUpdateTime(template.getUpdateTime());
        vo.setLogicOverridden(docTemplateLogicResolver.isOverridden(template.getTemplateCode()));
        vo.setPlaceholderCount(prdDocPlaceholderMapper.countByTemplate(template.getId()));
        vo.setUnmappedCount(prdDocPlaceholderMapper.countUnmapped(template.getId()));
        if (!withDetail) {
            vo.setScriptName(scriptName(template.getScriptCode()));
            return vo;
        }
        DocTemplateLogic logic = docTemplateLogicResolver.resolve(template);
        vo.setScriptName(scriptName(logic.scriptCode()));
        List<DocTemplateParamVO> params = new ArrayList<>();
        for (DocParamBinding binding : logic.paramBindings()) {
            DocTemplateParamVO paramVO = new DocTemplateParamVO();
            paramVO.setParamCode(binding.paramCode());
            paramVO.setValueSource(binding.valueSource());
            paramVO.setFieldCode(binding.fieldCode());
            paramVO.setConstValue(binding.constValue());
            params.add(paramVO);
        }
        vo.setRequiredParams(params);
        vo.setResultFields(docTemplateLogicResolver.resultFields(logic, template.getProdTypeId()));
        List<PrdDocPlaceholder> placeholders = prdDocPlaceholderMapper.selectByTemplate(template.getId());
        List<DocPlaceholderVO> placeholderVOs = new ArrayList<>();
        for (PrdDocPlaceholder placeholder : placeholders) {
            DocPlaceholderVO placeholderVO = new DocPlaceholderVO();
            placeholderVO.setId(placeholder.getId());
            placeholderVO.setPlaceholderCode(placeholder.getPlaceholderCode());
            placeholderVO.setPlaceholderName(placeholder.getPlaceholderName());
            placeholderVO.setFieldCode(placeholder.getFieldCode());
            placeholderVO.setMappedFlag(placeholder.getMappedFlag());
            placeholderVO.setSortNo(placeholder.getSortNo());
            placeholderVOs.add(placeholderVO);
        }
        vo.setPlaceholders(placeholderVOs);
        vo.setUnmappedCount(docTemplateRenderer.unmappedCodes(template, placeholders).size());
        return vo;
    }

    private void assertParamBinding(List<String> declared, DocTemplateParamDTO param) {
        if (!declared.contains(param.getParamCode())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "入参不属于取数逻辑：" + param.getParamCode());
        }
        DocParamSource source = DocParamSource.parse(param.getValueSource());
        boolean complete = source == DocParamSource.CONSTANT
                ? StringUtils.hasText(param.getConstValue())
                : StringUtils.hasText(param.getFieldCode());
        if (!complete) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_PARAM_REQUIRED, param.getParamCode());
        }
    }

    private boolean bindingComplete(DocParamBinding binding) {
        return DocParamSource.CONSTANT == DocParamSource.parse(binding.valueSource())
                ? StringUtils.hasText(binding.constValue())
                : StringUtils.hasText(binding.fieldCode());
    }

    private String scriptName(String scriptCode) {
        if (!StringUtils.hasText(scriptCode) || !docScriptRegistry.exists(scriptCode)) {
            return null;
        }
        return docScriptRegistry.require(scriptCode).getName();
    }

    private DocTemplateUploadDTO toUploadDTO(PrdDocTemplate template, DocTemplateUpdateDTO dto) {
        DocTemplateUploadDTO upload = new DocTemplateUploadDTO();
        upload.setTemplateCode(template.getTemplateCode());
        upload.setTemplateName(template.getTemplateName());
        upload.setTemplateType(template.getTemplateType());
        upload.setProdTypeId(template.getProdTypeId());
        upload.setFileName(dto.getFileName());
        upload.setStorageBucket(dto.getStorageBucket());
        upload.setStoragePath(dto.getStoragePath());
        upload.setSizeBytes(dto.getSizeBytes());
        upload.setMimeType(dto.getMimeType());
        upload.setContent(dto.getContent());
        upload.setRemark(dto.getRemark());
        return upload;
    }

    private void requireGeneratable(PrdDocTemplate template) {
        if (!DocTemplateType.GENERATABLE.name().equals(template.getTemplateType())) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_TYPE_NOT_GENERATABLE);
        }
    }

    private void requireType(Long prodTypeId) {
        if (prodTypeId == null) {
            return;
        }
        PrdType type = prdTypeMapper.selectById(prodTypeId);
        if (type == null) {
            throw new BizException(ErrorCode.PRODUCT_TYPE_NOT_FOUND);
        }
    }

    private PrdDocTemplate requireTemplate(Long templateId) {
        PrdDocTemplate template = templateId == null ? null : prdDocTemplateMapper.selectById(templateId);
        if (template == null) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_NOT_FOUND);
        }
        return template;
    }

    private Long requireUser() {
        Long userId = UserContextHolder.get();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHENTICATED);
        }
        return userId;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /**
     * 幂等执行：先抢占幂等键，业务失败则释放键位以便重试（R-035）。
     */
    private <T> T withIdempotent(String bizType, String idempotentKey, Supplier<T> action) {
        IdempotentUtil.check(redisTemplate, bizType, idempotentKey);
        try {
            return action.get();
        } catch (RuntimeException ex) {
            IdempotentUtil.release(redisTemplate, bizType, idempotentKey);
            throw ex;
        }
    }
}
