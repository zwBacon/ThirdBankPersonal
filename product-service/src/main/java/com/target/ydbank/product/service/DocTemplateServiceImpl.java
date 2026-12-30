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
import com.target.ydbank.product.dto.DocTemplateQueryDTO;
import com.target.ydbank.product.dto.DocTemplateUpdateDTO;
import com.target.ydbank.product.dto.DocTemplateUploadDTO;
import com.target.ydbank.product.dto.DocTemplateVO;
import com.target.ydbank.product.entity.PrdAttachType;
import com.target.ydbank.product.entity.PrdDocPlaceholder;
import com.target.ydbank.product.entity.PrdDocTemplate;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductExt;
import com.target.ydbank.product.entity.PrdType;
import com.target.ydbank.product.enums.DocTemplateType;
import com.target.ydbank.product.enums.EnableStatus;
import com.target.ydbank.product.enums.PlaceholderSourceType;
import com.target.ydbank.product.mapper.PrdAttachTypeMapper;
import com.target.ydbank.product.mapper.PrdDocPlaceholderMapper;
import com.target.ydbank.product.mapper.PrdDocTemplateMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdTypeMapper;
import com.target.ydbank.product.support.DocDataScript;
import com.target.ydbank.product.support.DocPlaceholderScanner;
import com.target.ydbank.product.support.DocScriptRegistry;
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
 * 关键约束：上传后自动扫描 ${} 占位符生成清单并映射取数脚本输出字段；
 * 占位符未完成映射的模板不可启用；可生成模板必须绑定已注册脚本（R-029、R-030）；
 * 模板变更只影响后续生成，不影响已生成文件；写操作携带幂等键（R-035），状态流转条件更新（R-034）。
 */
@Service
public class DocTemplateServiceImpl implements DocTemplateService {

    /** 上传模板幂等业务类型 */
    private static final String BIZ_TYPE_UPLOAD = "PRODUCT_DOC_TEMPLATE_UPLOAD";

    /** 修改模板幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "PRODUCT_DOC_TEMPLATE_UPDATE";

    /** 占位符映射幂等业务类型 */
    private static final String BIZ_TYPE_MAPPING = "PRODUCT_DOC_TEMPLATE_MAPPING";

    /** 模板状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "PRODUCT_DOC_TEMPLATE_STATUS";

    /** 删除模板幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "PRODUCT_DOC_TEMPLATE_DELETE";

    /** 占位符未完成映射标志 */
    private static final int MAPPED = 1;

    /** 占位符未映射标志 */
    private static final int UNMAPPED = 0;

    /** 模板正文文件名后缀 */
    private static final String TEXT_SUFFIX = ".txt";

    private final PrdDocTemplateMapper prdDocTemplateMapper;

    private final PrdDocPlaceholderMapper prdDocPlaceholderMapper;

    private final PrdTypeMapper prdTypeMapper;

    private final PrdAttachTypeMapper prdAttachTypeMapper;

    private final PrdProductMapper prdProductMapper;

    private final PrdProductExtMapper prdProductExtMapper;

    private final ProductFileGateway productFileGateway;

    private final DocScriptRegistry docScriptRegistry;

    private final DocTemplateRenderer docTemplateRenderer;

    private final DocPlaceholderScanner docPlaceholderScanner;

    private final StringRedisTemplate redisTemplate;

    public DocTemplateServiceImpl(PrdDocTemplateMapper prdDocTemplateMapper,
                                  PrdDocPlaceholderMapper prdDocPlaceholderMapper,
                                  PrdTypeMapper prdTypeMapper,
                                  PrdAttachTypeMapper prdAttachTypeMapper,
                                  PrdProductMapper prdProductMapper,
                                  PrdProductExtMapper prdProductExtMapper,
                                  ProductFileGateway productFileGateway,
                                  DocScriptRegistry docScriptRegistry,
                                  DocTemplateRenderer docTemplateRenderer,
                                  DocPlaceholderScanner docPlaceholderScanner,
                                  StringRedisTemplate redisTemplate) {
        this.prdDocTemplateMapper = prdDocTemplateMapper;
        this.prdDocPlaceholderMapper = prdDocPlaceholderMapper;
        this.prdTypeMapper = prdTypeMapper;
        this.prdAttachTypeMapper = prdAttachTypeMapper;
        this.prdProductMapper = prdProductMapper;
        this.prdProductExtMapper = prdProductExtMapper;
        this.productFileGateway = productFileGateway;
        this.docScriptRegistry = docScriptRegistry;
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
    public List<DocScriptVO> listScripts() {
        List<DocScriptVO> scripts = new ArrayList<>();
        for (DocDataScript script : docScriptRegistry.list()) {
            DocScriptVO vo = new DocScriptVO();
            vo.setScriptCode(script.getCode());
            vo.setScriptName(script.getName());
            vo.setDescription(script.getDescription());
            vo.setParamCodes(script.getParamCodes());
            vo.setOutputFields(script.getOutputFields());
            scripts.add(vo);
        }
        return scripts;
    }

    @Override
    public DocTemplateContentVO preview(Long templateId, Long productId) {
        PrdDocTemplate template = requireTemplate(templateId);
        List<PrdDocPlaceholder> placeholders = prdDocPlaceholderMapper.selectByTemplate(templateId);
        Map<String, String> fieldValues = loadFieldValues(productId);
        String content;
        if (productId == null) {
            // 未指定产品时只按常量替换，脚本取数因缺少产品入参不执行
            content = renderWithConstants(template, placeholders);
        } else {
            content = docTemplateRenderer.render(template, placeholders, fieldValues, productId);
        }
        DocTemplateContentVO vo = buildContentVO(template, content);
        vo.setUnmappedPlaceholders(unmappedCodes(placeholders));
        return vo;
    }

    @Override
    public DocTemplateContentVO download(Long templateId) {
        PrdDocTemplate template = requireTemplate(templateId);
        DocTemplateContentVO vo = buildContentVO(template,
                template.getContent() == null ? "" : template.getContent());
        vo.setUnmappedPlaceholders(unmappedCodes(prdDocPlaceholderMapper.selectByTemplate(templateId)));
        return vo;
    }

    /**
     * 上传模板：编码唯一、脚本须已注册、产品类型须存在；文件登记后扫描占位符。
     */
    private Long doUpload(DocTemplateUploadDTO dto) {
        requireUser();
        if (prdDocTemplateMapper.countByCode(dto.getTemplateCode()) > 0) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_CODE_DUPLICATED);
        }
        requireType(dto.getProdTypeId());
        if (StringUtils.hasText(dto.getScriptCode())) {
            docScriptRegistry.require(dto.getScriptCode());
        }
        PrdDocTemplate template = new PrdDocTemplate();
        template.setId(IdWorker.getId());
        template.setTemplateCode(dto.getTemplateCode());
        template.setTemplateName(dto.getTemplateName());
        template.setTemplateType(dto.getTemplateType());
        template.setProdTypeId(dto.getProdTypeId());
        template.setScriptCode(dto.getScriptCode());
        template.setScriptParams(dto.getScriptParams());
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
     * 修改模板：编码与类型不可改；传入正文即重新扫描占位符并重置映射。
     */
    private void doUpdate(Long templateId, DocTemplateUpdateDTO dto) {
        requireUser();
        PrdDocTemplate template = requireTemplate(templateId);
        requireType(dto.getProdTypeId());
        if (StringUtils.hasText(dto.getScriptCode())) {
            docScriptRegistry.require(dto.getScriptCode());
        }
        template.setTemplateName(dto.getTemplateName());
        template.setProdTypeId(dto.getProdTypeId());
        template.setScriptCode(dto.getScriptCode());
        template.setScriptParams(dto.getScriptParams());
        template.setRemark(dto.getRemark());
        boolean rescan = dto.getContent() != null;
        if (rescan) {
            template.setContent(dto.getContent());
        }
        if (prdDocTemplateMapper.updateById(template) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
        if (rescan) {
            prdDocPlaceholderMapper.logicDeleteByTemplate(templateId, UserContextHolder.get());
            scanPlaceholders(template);
        }
    }

    /**
     * 占位符映射：来源为脚本或产品字段时必须给出映射字段。
     */
    private void doMapPlaceholders(Long templateId, List<DocPlaceholderMapDTO> mappings) {
        requireUser();
        requireTemplate(templateId);
        if (mappings == null || mappings.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "占位符映射清单不能为空");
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
            if (!PlaceholderSourceType.CONSTANT.name().equals(mapping.getSourceType())
                    && !StringUtils.hasText(mapping.getFieldCode())) {
                throw new BizException(ErrorCode.PARAM_INVALID,
                        "占位符映射字段不能为空：" + mapping.getPlaceholderCode());
            }
            placeholder.setSourceType(mapping.getSourceType());
            placeholder.setFieldCode(mapping.getFieldCode());
            placeholder.setDefaultValue(mapping.getDefaultValue());
            placeholder.setMappedFlag(MAPPED);
            if (prdDocPlaceholderMapper.updateById(placeholder) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
        }
    }

    /**
     * 状态流转：启用前校验占位符映射与脚本绑定（《产品中心》11.6）。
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
     * 删除模板：已被附件类型引用时拒绝，逻辑删除并同步失效占位符清单。
     */
    private void doDelete(Long templateId) {
        requireUser();
        PrdDocTemplate template = requireTemplate(templateId);
        Long referenced = prdAttachTypeMapper.selectCount(Wrappers.<PrdAttachType>lambdaQuery()
                .eq(PrdAttachType::getDocTemplateId, templateId));
        if (referenced != null && referenced > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "模板已被附件类型引用，不可删除");
        }
        prdDocPlaceholderMapper.logicDeleteByTemplate(templateId, UserContextHolder.get());
        prdDocTemplateMapper.deleteById(template.getId());
    }

    private void assertEnableable(PrdDocTemplate template) {
        if (DocTemplateType.GENERATABLE.name().equals(template.getTemplateType())) {
            if (!StringUtils.hasText(template.getScriptCode())
                    || !docScriptRegistry.exists(template.getScriptCode())) {
                throw new BizException(ErrorCode.DOC_TEMPLATE_SCRIPT_REQUIRED);
            }
        }
        List<String> unmapped = unmappedCodes(prdDocPlaceholderMapper.selectByTemplate(template.getId()));
        if (!unmapped.isEmpty()) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_PLACEHOLDER_UNMAPPED, String.join("、", unmapped));
        }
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
            placeholder.setSourceType(PlaceholderSourceType.SCRIPT.name());
            placeholder.setMappedFlag(UNMAPPED);
            placeholder.setSortNo(sortNo++);
            prdDocPlaceholderMapper.insert(placeholder);
        }
    }

    /**
     * 预览渲染兜底：只替换常量占位符，其余保留空值。
     */
    private String renderWithConstants(PrdDocTemplate template, List<PrdDocPlaceholder> placeholders) {
        String content = template.getContent() == null ? "" : template.getContent();
        for (PrdDocPlaceholder placeholder : placeholders) {
            if (!PlaceholderSourceType.CONSTANT.name().equals(placeholder.getSourceType())) {
                content = content.replace("${" + placeholder.getPlaceholderCode() + "}", "");
                continue;
            }
            String value = placeholder.getDefaultValue() == null ? "" : placeholder.getDefaultValue();
            content = content.replace("${" + placeholder.getPlaceholderCode() + "}", value);
        }
        return content;
    }

    private Map<String, String> loadFieldValues(Long productId) {
        if (productId == null) {
            return Map.of();
        }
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

    private List<String> unmappedCodes(List<PrdDocPlaceholder> placeholders) {
        List<String> codes = new ArrayList<>();
        for (PrdDocPlaceholder placeholder : placeholders) {
            if (!Integer.valueOf(MAPPED).equals(placeholder.getMappedFlag())) {
                codes.add(placeholder.getPlaceholderCode());
            }
        }
        return codes;
    }

    private DocTemplateVO toVO(PrdDocTemplate template, boolean withPlaceholders) {
        DocTemplateVO vo = new DocTemplateVO();
        vo.setId(template.getId());
        vo.setTemplateCode(template.getTemplateCode());
        vo.setTemplateName(template.getTemplateName());
        vo.setTemplateType(template.getTemplateType());
        vo.setProdTypeId(template.getProdTypeId());
        vo.setFileId(template.getFileId());
        vo.setScriptCode(template.getScriptCode());
        vo.setScriptName(scriptName(template.getScriptCode()));
        vo.setScriptParams(template.getScriptParams());
        vo.setStatus(template.getStatus());
        vo.setRemark(template.getRemark());
        vo.setCreateTime(template.getCreateTime());
        vo.setUpdateTime(template.getUpdateTime());
        if (withPlaceholders) {
            List<PrdDocPlaceholder> placeholders = prdDocPlaceholderMapper.selectByTemplate(template.getId());
            List<DocPlaceholderVO> vos = new ArrayList<>();
            for (PrdDocPlaceholder placeholder : placeholders) {
                DocPlaceholderVO placeholderVO = new DocPlaceholderVO();
                placeholderVO.setId(placeholder.getId());
                placeholderVO.setPlaceholderCode(placeholder.getPlaceholderCode());
                placeholderVO.setPlaceholderName(placeholder.getPlaceholderName());
                placeholderVO.setSourceType(placeholder.getSourceType());
                placeholderVO.setFieldCode(placeholder.getFieldCode());
                placeholderVO.setDefaultValue(placeholder.getDefaultValue());
                placeholderVO.setMappedFlag(placeholder.getMappedFlag());
                placeholderVO.setSortNo(placeholder.getSortNo());
                vos.add(placeholderVO);
            }
            vo.setPlaceholders(vos);
            vo.setUnmappedCount(unmappedCodes(placeholders).size());
            return vo;
        }
        vo.setUnmappedCount(prdDocPlaceholderMapper.countUnmapped(template.getId()));
        return vo;
    }

    private String scriptName(String scriptCode) {
        if (!StringUtils.hasText(scriptCode) || !docScriptRegistry.exists(scriptCode)) {
            return null;
        }
        return docScriptRegistry.require(scriptCode).getName();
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
