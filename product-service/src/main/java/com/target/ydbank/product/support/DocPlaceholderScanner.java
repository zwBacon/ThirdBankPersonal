package com.target.ydbank.product.support;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 模板占位符扫描器：上传模板后自动识别 {@code ${}} 占位符生成清单（《产品中心》11.6）。
 */
@Component
public class DocPlaceholderScanner {

    /** 占位符语法：${编码}，编码限字母数字、下划线与短横线 */
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\$\\{([A-Za-z0-9_-]{1,128})}");

    /**
     * 扫描模板正文中的占位符编码，去重并保持出现顺序。
     */
    public List<String> scan(String content) {
        if (content == null || content.isEmpty()) {
            return List.of();
        }
        Set<String> codes = new LinkedHashSet<>();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(content);
        while (matcher.find()) {
            codes.add(matcher.group(1));
        }
        return new ArrayList<>(codes);
    }

    /**
     * 按占位符取值替换正文：单次扫描完成替换，避免取到的值再次被当作占位符替换。
     *
     * @param content 模板正文
     * @param values  占位符编码 → 取值
     * @return 替换后的正文，未提供取值的占位符保留原样
     */
    public String fill(String content, Map<String, String> values) {
        if (content == null || content.isEmpty() || values == null || values.isEmpty()) {
            return content == null ? "" : content;
        }
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(content);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String value = values.get(matcher.group(1));
            matcher.appendReplacement(result, Matcher.quoteReplacement(value == null ? matcher.group() : value));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
