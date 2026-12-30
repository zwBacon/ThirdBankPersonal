package com.target.ydbank.product.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ydbank.product.entity.PrdDocPlaceholder;
import com.target.ydbank.product.entity.PrdDocTemplate;
import com.target.ydbank.product.enums.PlaceholderSourceType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 文档模板渲染器：按占位符映射取数并替换模板正文（《产品中心》11.6）。
 * <p>
 * 取数优先级：占位符声明的来源类型（SCRIPT / FIELD / CONSTANT）；
 * 脚本取数统一经 {@link DocScriptExecutor} 施加 R-029、R-030 的治理约束。
 * 模板变更只影响后续生成，已生成文件保留其文件柜版本。
 */
@Component
public class DocTemplateRenderer {

    private static final Logger log = LoggerFactory.getLogger(DocTemplateRenderer.class);

    /** 模板正文中未映射占位符的替换值 */
    private static final String EMPTY_VALUE = "";

    private final DocScriptExecutor docScriptExecutor;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public DocTemplateRenderer(DocScriptExecutor docScriptExecutor) {
        this.docScriptExecutor = docScriptExecutor;
    }

    /**
     * 渲染模板正文。
     *
     * @param template     文档模板
     * @param placeholders 占位符映射清单
     * @param fieldValues  产品字段值（字段编码 → 值）
     * @param productId    产品 ID，作为脚本入参
     * @return 渲染后的正文
     */
    public String render(PrdDocTemplate template, List<PrdDocPlaceholder> placeholders,
                         Map<String, String> fieldValues, Long productId) {
        String content = template.getContent() == null ? EMPTY_VALUE : template.getContent();
        Map<String, String> scriptValues = executeScript(template, productId);
        Map<String, String> values = fieldValues == null ? Map.of() : fieldValues;
        for (PrdDocPlaceholder placeholder : placeholders) {
            String value = resolve(placeholder, scriptValues, values);
            content = content.replace("${" + placeholder.getPlaceholderCode() + "}",
                    value == null ? EMPTY_VALUE : value);
        }
        return content;
    }

    /**
     * 执行模板绑定的取数脚本，未绑定脚本时返回空集合。
     */
    public Map<String, String> executeScript(PrdDocTemplate template, Long productId) {
        if (!StringUtils.hasText(template.getScriptCode())) {
            return Map.of();
        }
        Map<String, String> params = parseScriptParams(template.getScriptParams());
        if (productId != null) {
            params.put("productId", String.valueOf(productId));
        }
        return docScriptExecutor.execute(template.getScriptCode(), params);
    }

    /**
     * 脚本参数解析：JSON 对象转键值对，格式非法时按无参数处理并告警。
     */
    Map<String, String> parseScriptParams(String scriptParams) {
        if (!StringUtils.hasText(scriptParams)) {
            return new HashMap<>();
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(scriptParams, new TypeReference<>() {
            });
            Map<String, String> params = new HashMap<>();
            parsed.forEach((key, value) -> params.put(key, value == null ? null : String.valueOf(value)));
            return params;
        } catch (Exception ex) {
            log.warn("文档模板脚本参数格式非法，按无参数处理：{}", ex.getMessage());
            return new HashMap<>();
        }
    }

    private String resolve(PrdDocPlaceholder placeholder, Map<String, String> scriptValues,
                           Map<String, String> fieldValues) {
        String sourceType = placeholder.getSourceType();
        if (PlaceholderSourceType.CONSTANT.name().equals(sourceType)) {
            return placeholder.getDefaultValue();
        }
        if (PlaceholderSourceType.FIELD.name().equals(sourceType)) {
            String fieldCode = placeholder.getFieldCode();
            return fieldCode == null ? placeholder.getDefaultValue() : fieldValues.get(fieldCode);
        }
        String fieldCode = placeholder.getFieldCode();
        String value = fieldCode == null ? null : scriptValues.get(fieldCode);
        return value == null ? placeholder.getDefaultValue() : value;
    }
}
