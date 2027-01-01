package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.entity.PrdDocPlaceholder;
import com.target.ydbank.product.entity.PrdDocTemplate;
import com.target.ydbank.product.enums.DocParamSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 文档模板渲染器：按生效取数逻辑取数并替换模板正文（《产品中心》11.6）。
 * <p>
 * 生成文件时必须同时满足：
 * 1. 取数逻辑声明的必需入参全部取到值，否则生成失败并告知缺失入参；
 * 2. 正文中的占位符全部完成「结果字段 → 占位符」映射且取数逻辑返回了对应字段，否则生成失败并告知未覆盖的占位符。
 * <p>
 * 取数统一经 {@link DocScriptExecutor} 施加 R-029、R-030 的治理约束；
 * 生效取数逻辑由 {@link DocTemplateLogicResolver} 解析，代码覆盖优先于页面配置。
 * 模板变更只影响后续生成，已生成文件保留其文件柜版本。
 */
@Component
public class DocTemplateRenderer {

    /** 生成上下文中的产品 ID 键，供入参按产品字段取值 */
    public static final String CONTEXT_PRODUCT_ID = "productId";

    /** 占位符已映射标志 */
    private static final int MAPPED = 1;

    private final DocScriptExecutor docScriptExecutor;

    private final DocTemplateLogicResolver docTemplateLogicResolver;

    private final DocPlaceholderScanner docPlaceholderScanner;

    public DocTemplateRenderer(DocScriptExecutor docScriptExecutor,
                               DocTemplateLogicResolver docTemplateLogicResolver,
                               DocPlaceholderScanner docPlaceholderScanner) {
        this.docScriptExecutor = docScriptExecutor;
        this.docTemplateLogicResolver = docTemplateLogicResolver;
        this.docPlaceholderScanner = docPlaceholderScanner;
    }

    /**
     * 渲染模板正文：必需入参缺失或占位符未全部覆盖时直接失败。
     *
     * @param template      文档模板
     * @param placeholders  占位符映射清单
     * @param productValues 产品字段值（字段编码 → 值）
     * @param productId     产品 ID，作为生成上下文供入参取值
     * @return 渲染后的正文
     */
    public String render(PrdDocTemplate template, List<PrdDocPlaceholder> placeholders,
                         Map<String, String> productValues, Long productId) {
        DocTemplateLogic logic = docTemplateLogicResolver.resolve(template);
        DocDataScript script = docTemplateLogicResolver.requireScript(logic);
        Map<String, String> params = resolveParams(logic, script, productValues, productId);
        Map<String, String> scriptValues = docScriptExecutor.execute(logic.scriptCode(), params);
        String content = template.getContent() == null ? "" : template.getContent();
        Map<String, PrdDocPlaceholder> index = index(placeholders);
        Map<String, String> placeholderValues = new LinkedHashMap<>();
        List<String> unresolved = new ArrayList<>();
        for (String code : docPlaceholderScanner.scan(content)) {
            PrdDocPlaceholder placeholder = index.get(code);
            if (!isMapped(placeholder) || !scriptValues.containsKey(placeholder.getFieldCode())) {
                unresolved.add(code);
                continue;
            }
            String value = scriptValues.get(placeholder.getFieldCode());
            placeholderValues.put(code, value == null ? "" : value);
        }
        if (!unresolved.isEmpty()) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_PLACEHOLDER_UNRESOLVED, String.join("、", unresolved));
        }
        return docPlaceholderScanner.fill(content, placeholderValues);
    }

    /**
     * 未能取数的占位符清单：模板正文中有占位符但未完成映射。
     */
    public List<String> unmappedCodes(PrdDocTemplate template, List<PrdDocPlaceholder> placeholders) {
        Map<String, PrdDocPlaceholder> index = index(placeholders);
        List<String> unmapped = new ArrayList<>();
        for (String code : docPlaceholderScanner.scan(template.getContent())) {
            if (!isMapped(index.get(code))) {
                unmapped.add(code);
            }
        }
        return unmapped;
    }

    /**
     * 必需入参取值：按绑定从产品字段或固定值取数，缺失即失败并列出入参编码。
     */
    private Map<String, String> resolveParams(DocTemplateLogic logic, DocDataScript script,
                                              Map<String, String> productValues, Long productId) {
        Map<String, String> context = new LinkedHashMap<>();
        if (productValues != null) {
            context.putAll(productValues);
        }
        if (productId != null) {
            context.put(CONTEXT_PRODUCT_ID, String.valueOf(productId));
        }
        Map<String, String> params = new LinkedHashMap<>();
        List<String> missing = new ArrayList<>();
        for (String paramCode : script.getParamCodes() == null ? List.<String>of() : script.getParamCodes()) {
            DocParamBinding binding = logic.paramBindings().stream()
                    .filter(item -> paramCode.equals(item.paramCode()))
                    .findFirst().orElse(null);
            String value = resolveParamValue(binding, context);
            if (!StringUtils.hasText(value)) {
                missing.add(paramCode);
                continue;
            }
            params.put(paramCode, value);
        }
        if (!missing.isEmpty()) {
            throw new BizException(ErrorCode.DOC_TEMPLATE_PARAM_REQUIRED, String.join("、", missing));
        }
        return params;
    }

    /**
     * 单入参取值：固定值直接取常量，产品字段从生成上下文取。
     */
    private String resolveParamValue(DocParamBinding binding, Map<String, String> context) {
        if (binding == null) {
            return null;
        }
        if (DocParamSource.CONSTANT == DocParamSource.parse(binding.valueSource())) {
            return binding.constValue();
        }
        return binding.fieldCode() == null ? null : context.get(binding.fieldCode());
    }

    private Map<String, PrdDocPlaceholder> index(List<PrdDocPlaceholder> placeholders) {
        Map<String, PrdDocPlaceholder> index = new LinkedHashMap<>();
        if (placeholders != null) {
            for (PrdDocPlaceholder placeholder : placeholders) {
                index.put(placeholder.getPlaceholderCode(), placeholder);
            }
        }
        return index;
    }

    private boolean isMapped(PrdDocPlaceholder placeholder) {
        return placeholder != null
                && Integer.valueOf(MAPPED).equals(placeholder.getMappedFlag())
                && StringUtils.hasText(placeholder.getFieldCode());
    }
}
