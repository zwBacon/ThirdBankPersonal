package com.target.ufs.product.service.v2;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.common.util.DictCompatMapper;
import com.target.ufs.product.dto.v2.request.FieldRuleQueryRequest;
import com.target.ufs.product.dto.v2.response.FieldRuleResp;
import com.target.ufs.product.entity.config.FieldRuleConfig;
import com.target.ufs.product.entity.dict.AurumDictItem;
import com.target.ufs.product.mapper.config.FieldRuleConfigMapper;
import com.target.ufs.product.mapper.dict.AurumDictItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * T03：产品字段规则（契约 §2.6）。
 *
 * <p>数据源：{@code aurum_field_rule_config}（6 类产品类型，合计 324 行）+ {@code aurum_dict_item}。</p>
 * <p>{@code ext_json} 负责展示增强：fieldName/step/isCommon/defaultValue/defaultSource/dictType/
 * errorCode/errorMessage/order/crossRules。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductFieldRuleService {

    /** ext_json 中未配置 order 时排在最后 */
    private static final int DEFAULT_ORDER = 9999;

    private final FieldRuleConfigMapper fieldRuleConfigMapper;
    private final AurumDictItemMapper dictItemMapper;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public FieldRuleResp query(FieldRuleQueryRequest req) {
        String productType = req.getProductType().trim();
        List<FieldRuleConfig> configs = fieldRuleConfigMapper.selectList(
                Wrappers.<FieldRuleConfig>lambdaQuery()
                        .eq(FieldRuleConfig::getProductType, productType)
                        .eq(FieldRuleConfig::getStatus, "ENABLED")
                        .orderByAsc(FieldRuleConfig::getId));
        if (configs.isEmpty()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    "产品类型未配置字段规则: " + productType);
        }

        Map<String, FieldRuleConfig> byCode = new LinkedHashMap<>();
        for (FieldRuleConfig c : configs) {
            byCode.put(c.getFieldCode(), c);
        }
        assertFieldCodesExist(req.getFieldCodes(), byCode.keySet());

        Set<String> stepFilter = req.getSteps() == null ? Set.of() : new HashSet<>(req.getSteps());
        List<FieldRuleConfig> selected = configs.stream()
                .filter(c -> req.getFieldCodes() == null || req.getFieldCodes().isEmpty()
                        || req.getFieldCodes().contains(c.getFieldCode()))
                .toList();

        List<FieldRuleResp.Rule> rules = new ArrayList<>();
        for (FieldRuleConfig c : selected) {
            FieldRuleResp.Rule rule = toRule(c);
            if (stepFilter.isEmpty() || stepFilter.contains(rule.getStep())) {
                rules.add(rule);
            }
        }
        rules.sort(Comparator.comparing(FieldRuleResp.Rule::getOrder,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(FieldRuleResp.Rule::getFieldCode));

        fillDictOptions(rules);

        FieldRuleResp resp = new FieldRuleResp();
        resp.setProductType(productType);
        resp.setTotal(rules.size());
        resp.setRules(rules);
        return resp;
    }

    // ==================== 组装 ====================

    private void assertFieldCodesExist(List<String> requested, Set<String> configured) {
        if (requested == null || requested.isEmpty()) {
            return;
        }
        List<String> missing = requested.stream().filter(code -> !configured.contains(code)).toList();
        if (!missing.isEmpty()) {
            throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                    "未知字段码: " + String.join(",", missing));
        }
    }

    private FieldRuleResp.Rule toRule(FieldRuleConfig c) {
        JsonNode ext = readJson(c.getExtJson());
        FieldRuleResp.Rule r = new FieldRuleResp.Rule();
        r.setFieldCode(c.getFieldCode());
        r.setFieldType(c.getFieldType());
        r.setFieldName(textOf(ext, "fieldName"));
        r.setStep(textOf(ext, "step"));
        r.setIsCommon(boolOf(ext, "isCommon", false));
        r.setDefaultValue(valueOf(ext, "defaultValue"));
        r.setDefaultSource(textOf(ext, "defaultSource"));
        r.setDictType(textOf(ext, "dictType"));
        r.setErrorCode(textOf(ext, "errorCode"));
        r.setErrorMessage(textOf(ext, "errorMessage"));
        r.setOrder(intOf(ext, "order", DEFAULT_ORDER));
        r.setCrossRules(crossRulesOf(ext));

        r.setVisible(flagOf(c.getVisibleRuleJson(), true));
        r.setRequired(flagOf(c.getRequiredRuleJson(), false));
        r.setReadonly(flagOf(c.getReadonlyRuleJson(), false));

        r.setVisibleRule(c.getVisibleRuleJson());
        r.setRequiredRule(c.getRequiredRuleJson());
        r.setReadonlyRule(c.getReadonlyRuleJson());
        r.setValidateRule(c.getValidateRuleJson());
        r.setPermissionRule(c.getPermissionRuleJson());
        return r;
    }

    private void fillDictOptions(List<FieldRuleResp.Rule> rules) {
        Set<String> dictTypes = new HashSet<>();
        for (FieldRuleResp.Rule r : rules) {
            if (r.getDictType() != null && !r.getDictType().isBlank()) {
                dictTypes.add(r.getDictType());
            }
        }
        if (dictTypes.isEmpty()) {
            return;
        }
        List<AurumDictItem> items = dictItemMapper.selectList(Wrappers.<AurumDictItem>lambdaQuery()
                .in(AurumDictItem::getTypeCode, dictTypes)
                .orderByAsc(AurumDictItem::getSortOrder));
        Map<String, List<FieldRuleResp.DictOption>> byType = new HashMap<>();
        for (AurumDictItem item : items) {
            if (!BoolStrEnum.TRUE.getCode().equalsIgnoreCase(item.getEnabledFlag())
                    && !"1".equals(item.getEnabledFlag())) {
                continue;
            }
            FieldRuleResp.DictOption opt = new FieldRuleResp.DictOption();
            opt.setCode(item.getItemCode());
            opt.setLabel(item.getItemLabel());
            opt.setValue(item.getItemValue());
            opt.setExtra(item.getItemExtra());
            JsonNode extra = readJson(item.getItemExtra());
            opt.setTheme(DictCompatMapper.themeOf(textOf(extra, "theme"), textOf(extra, "color")));
            byType.computeIfAbsent(item.getTypeCode(), k -> new ArrayList<>()).add(opt);
        }
        for (FieldRuleResp.Rule r : rules) {
            if (r.getDictType() != null) {
                r.setOptions(byType.getOrDefault(r.getDictType(), List.of()));
            }
        }
    }

    // ==================== ext_json 解析 ====================

    private JsonNode readJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            log.warn("规则 JSON 解析失败，按缺省处理: {}", json);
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

    private String valueOf(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        JsonNode v = node.get(field);
        return v.isValueNode() ? v.asText() : v.toString();
    }

    private boolean boolOf(JsonNode node, String field, boolean defaultValue) {
        if (node == null || !node.hasNonNull(field)) {
            return defaultValue;
        }
        JsonNode v = node.get(field);
        if (v.isBoolean()) {
            return v.asBoolean();
        }
        return "true".equalsIgnoreCase(v.asText());
    }

    private int intOf(JsonNode node, String field, int defaultValue) {
        if (node == null || !node.hasNonNull(field)) {
            return defaultValue;
        }
        JsonNode v = node.get(field);
        return v.isNumber() ? v.asInt() : defaultValue;
    }

    private Object crossRulesOf(JsonNode ext) {
        if (ext == null || !ext.hasNonNull("crossRules")) {
            return null;
        }
        return objectMapper.convertValue(ext.get("crossRules"), Object.class);
    }

    /**
     * 规则 JSON → 布尔展示值。
     *
     * <p>支持三种写法：{@code true/false}、{@code {"value":true}}、条件表达式（非空即视为启用，
     * 前端结合原始规则求值）。</p>
     */
    private boolean flagOf(String ruleJson, boolean defaultValue) {
        JsonNode node = readJson(ruleJson);
        if (node == null || node.isNull()) {
            return defaultValue;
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
        return defaultValue;
    }
}
