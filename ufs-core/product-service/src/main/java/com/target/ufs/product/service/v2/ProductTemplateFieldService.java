package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.dto.v2.response.TemplateFieldResp;
import com.target.ufs.product.entity.config.FieldRuleConfig;
import com.target.ufs.product.entity.template.AurumProductTemplate;
import com.target.ufs.product.mapper.config.FieldRuleConfigMapper;
import com.target.ufs.product.mapper.template.AurumProductTemplateMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * T04：产品模板属性清单（契约 §2.9）。
 *
 * <p>属性清单由产品类型决定；模板只提供 {@code template_config} 预填值，不允许新增/删除字段。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductTemplateFieldService {

    private static final int DEFAULT_ORDER = 9999;
    private static final String DEFAULT_RULE_VERSION = "1";

    private final FieldRuleConfigMapper fieldRuleConfigMapper;
    private final AurumProductTemplateMapper templateMapper;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public TemplateFieldResp query(String productType, String templateId, String stage) {
        if (productType == null || productType.isBlank()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2, "productType 不能为空");
        }
        String type = productType.trim();
        List<FieldRuleConfig> configs = fieldRuleConfigMapper.selectList(
                Wrappers.<FieldRuleConfig>lambdaQuery()
                        .eq(FieldRuleConfig::getProductType, type)
                        .eq(FieldRuleConfig::getStatus, "ENABLED")
                        .orderByAsc(FieldRuleConfig::getId));
        if (configs.isEmpty()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2, "产品类型未配置字段规则: " + type);
        }

        Map<String, Object> prefill = templatePrefill(templateId, configs);

        List<TemplateFieldResp.Field> all = new ArrayList<>();
        for (FieldRuleConfig c : configs) {
            all.add(toField(c, prefill));
        }
        all.sort(Comparator.comparing(TemplateFieldResp.Field::getOrder,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(TemplateFieldResp.Field::getFieldCode));

        List<TemplateFieldResp.Field> common = all.stream().filter(TemplateFieldResp.Field::isCommon).toList();
        List<TemplateFieldResp.Field> feature = all.stream().filter(f -> !f.isCommon()).toList();

        TemplateFieldResp.Group commonGroup = new TemplateFieldResp.Group();
        commonGroup.setKey("COMMON");
        commonGroup.setLabel("通用字段");
        commonGroup.setFields(new ArrayList<>(common));

        TemplateFieldResp.Group featureGroup = new TemplateFieldResp.Group();
        featureGroup.setKey("FEATURE");
        featureGroup.setLabel("特性字段");
        featureGroup.setFields(new ArrayList<>(feature));

        TemplateFieldResp.Summary summary = summaryOf(common.size(), feature.size());

        TemplateFieldResp resp = new TemplateFieldResp();
        resp.setProductType(type);
        resp.setTemplateId(templateId);
        resp.setStage(stage == null || stage.isBlank() ? "CREATE" : stage);
        resp.setEditable(false);
        resp.setRuleVersion(ruleVersion(configs));
        resp.setGroups(List.of(commonGroup, featureGroup));
        resp.setCommonFields(common);
        resp.setFeatureFields(feature);
        resp.setFields(all);
        resp.setSummary(summary);
        return resp;
    }

    @Transactional(readOnly = true)
    public AurumProductTemplate querySingleTemplate(String productType, String templateId) {
        if (productType == null || productType.isBlank()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2, "产品类型 不能为空");
        }

        if (templateId == null || templateId.isBlank()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2, "产品模板ID 不能为空");
        }

        AurumProductTemplate template = templateMapper.selectOne(
                Wrappers.<AurumProductTemplate>lambdaQuery()
                        .eq(AurumProductTemplate::getId, templateId)
                        .eq(AurumProductTemplate::getProductType, productType)
                        .last("limit 1"));

        if (template == null) {
            throw new V2BizException(ErrorCodeEnum.TEMPLATE_NOT_EXIST);
        }

        return template;
    }

    // ==================== 组装 ====================

    /** 供单测：common/feature → summary。 */
    public static TemplateFieldResp.Summary summaryOf(int commonCount, int featureCount) {
        TemplateFieldResp.Summary s = new TemplateFieldResp.Summary();
        s.setCommonCount(commonCount);
        s.setFeatureCount(featureCount);
        s.setTotal(commonCount + featureCount);
        return s;
    }

    private TemplateFieldResp.Field toField(FieldRuleConfig c, Map<String, Object> prefill) {
        JsonNode ext = readJson(c.getExtJson());
        TemplateFieldResp.Field f = new TemplateFieldResp.Field();
        f.setFieldCode(c.getFieldCode());
        f.setFieldName(textOf(ext, "fieldName"));
        f.setCommon(boolOf(ext, "isCommon"));
        f.setRequired(requiredOf(c, ext));
        f.setDataType(c.getFieldType());
        f.setDictType(textOf(ext, "dictType"));
        String source = textOf(ext, "defaultSource");
        f.setDefaultValueSource(source == null ? "NONE" : source);
        f.setDefaultValue(defaultOf(c.getFieldCode(), ext, source, prefill));
        f.setStep(textOf(ext, "step"));
        f.setOrder(intOf(ext, "order"));
        f.setErrorCode(textOf(ext, "errorCode"));
        f.setErrorMessage(textOf(ext, "errorMessage"));
        f.setDictCode(textOf(ext, "dictCode"));
        return f;
    }

    /** TEMPLATE_PREFILL 才允许被 template_config 覆盖；SYSTEM 来源不生效。 */
    private Object defaultOf(String fieldCode, JsonNode ext, String source, Map<String, Object> prefill) {
        if ("TEMPLATE_PREFILL".equals(source) && prefill.containsKey(fieldCode)) {
            return prefill.get(fieldCode);
        }
        if (ext == null || !ext.hasNonNull("defaultValue")) {
            return null;
        }
        JsonNode v = ext.get("defaultValue");
        return v.isValueNode() ? v.asText() : objectMapper.convertValue(v, Object.class);
    }

    /**
     * 读取模板预填值；清单外字段告警并忽略（不下发、不阻断只读）。
     */
    private Map<String, Object> templatePrefill(String templateId, List<FieldRuleConfig> configs) {
        if (templateId == null || templateId.isBlank()) {
            return Map.of();
        }
        AurumProductTemplate template = templateMapper.selectOne(
                Wrappers.<AurumProductTemplate>lambdaQuery()
                        .eq(AurumProductTemplate::getTemplateCode, templateId)
                        .last("limit 1"));
        if (template == null) {
            return Map.of();
        }
        JsonNode config = readJson(template.getTemplateConfig());
        if (config == null || !config.isObject()) {
            return Map.of();
        }
        Map<String, String> known = new LinkedHashMap<>();
        for (FieldRuleConfig c : configs) {
            known.put(c.getFieldCode(), c.getFieldCode());
        }
        Map<String, Object> prefill = new LinkedHashMap<>();
        Iterator<Map.Entry<String, JsonNode>> it = config.fields();
        while (it.hasNext()) {
            Map.Entry<String, JsonNode> e = it.next();
            if (!known.containsKey(e.getKey())) {
                log.warn("模板 {} 配置了清单外字段键 {}，已忽略", templateId, e.getKey());
                continue;
            }
            JsonNode v = e.getValue();
            prefill.put(e.getKey(), v.isValueNode() ? v.asText() : objectMapper.convertValue(v, Object.class));
        }
        return prefill;
    }

    /** 规则版本取配置最后更新日期（yyyy.MM.dd），无更新日期时退化为 id 版本。 */
    private String ruleVersion(List<FieldRuleConfig> configs) {
        String max = null;
        for (FieldRuleConfig c : configs) {
            if (c.getUpdatedAt() != null && (max == null || c.getUpdatedAt().compareTo(max) > 0)) {
                max = c.getUpdatedAt();
            }
        }
        if (max == null || max.length() < 10) {
            return DEFAULT_RULE_VERSION;
        }
        try {
            LocalDate d = LocalDate.parse(max.substring(0, 10));
            return d.format(DateTimeFormatter.ofPattern("yyyy.MM.dd"));
        } catch (Exception e) {
            return DEFAULT_RULE_VERSION;
        }
    }

    private boolean requiredOf(FieldRuleConfig c, JsonNode ext) {
        if (boolOf(ext, "required")) {
            return true;
        }
        JsonNode node = readJson(c.getRequiredRuleJson());
        if (node == null || node.isNull()) {
            return false;
        }
        if (node.isBoolean()) {
            return node.asBoolean();
        }
        if (node.isObject()) {
            JsonNode v = node.get("value");
            return v == null || !v.isBoolean() || v.asBoolean();
        }
        if (node.isTextual()) {
            return "true".equalsIgnoreCase(node.asText());
        }
        return false;
    }

    // ==================== JSON 工具 ====================

    private JsonNode readJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            log.warn("字段规则 JSON 解析失败，按缺省处理: {}", json);
            return null;
        }
    }

    private String textOf(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        JsonNode v = node.get(field);
        return v.isValueNode() ? v.asText() : v.toString();
    }

    private boolean boolOf(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return false;
        }
        JsonNode v = node.get(field);
        return v.isBoolean() ? v.asBoolean() : "true".equalsIgnoreCase(v.asText());
    }

    private int intOf(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return DEFAULT_ORDER;
        }
        JsonNode v = node.get(field);
        return v.isNumber() ? v.asInt() : DEFAULT_ORDER;
    }
}
